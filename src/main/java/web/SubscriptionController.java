package web;

import billing.Billing;
import exception.DuplicateSubscriptionException;
import exception.InvalidSubscriptionException;
import exception.SubscriptionNotFoundException;
import io.javalin.http.Context;
import model.CorporateSubscription;
import model.FanZonePass;
import model.Subscription;
import model.UserSubscription;
import web.dto.CreateSubscriptionRequest;
import web.dto.PaymentRequest;

import java.util.Map;

public class SubscriptionController {

    private final Billing billing;

    public SubscriptionController(Billing billing) {
        this.billing = billing;
    }

    // GET /api/subscriptions
    public void getAll(Context ctx) {
        ctx.status(200).json(billing.getAllSubscriptions());
    }

    // GET /api/subscriptions/vip?min=8000
    public void getVip(Context ctx) {
        String minParam = ctx.queryParam("min");
        // !Порог VIP-клиента для концертных билетов — 8000 руб.
        double minPrice = 8000.0;
        if (minParam != null && !minParam.isBlank()) {
            try {
                minPrice = Double.parseDouble(minParam);
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("Параметр 'min' должен быть числом");
            }
        }
        ctx.status(200).json(billing.findVipClients(minPrice));
    }

    // POST /api/subscriptions
    public void create(Context ctx) throws DuplicateSubscriptionException {
        CreateSubscriptionRequest req = ctx.bodyAsClass(CreateSubscriptionRequest.class);
        if (req.getEmail() == null || req.getEmail().isBlank()) {
            throw new InvalidSubscriptionException("Поле 'email' обязательно для заполнения");
        }

        Subscription sub;
        if ("CORPORATE".equalsIgnoreCase(req.getType())) {
            sub = new CorporateSubscription(req.getOwnerName(), req.getBasePrice(),
                    req.getTier(), req.getLicensesCount());
        } else if ("USER".equalsIgnoreCase(req.getType())) {
            sub = new UserSubscription(req.getOwnerName(), req.getBasePrice(), req.getTier());
        } else {
            throw new InvalidSubscriptionException("Неизвестный тип подписки: " + req.getType()
                    + ". Ожидается USER или CORPORATE");
        }
        // !Телефон задаём сеттером: в наших конструкторах его нет
        sub.setPhone(req.getPhone());

        if (req.getOptions() != null) {
            for (FanZonePass option : req.getOptions()) {
                sub.addOption(option);
            }
        }

        billing.registerSubscription(req.getEmail(), sub);
        ctx.status(201).json(Map.of(
                "message", "Подписка успешно зарегистрирована",
                "email", req.getEmail(),
                "totalPrice", sub.calculateBillingPrice()
        ));
    }

    // POST /api/billing/pay
    public void pay(Context ctx) throws SubscriptionNotFoundException {
        PaymentRequest req = ctx.bodyAsClass(PaymentRequest.class);
        if (req.getEmail() == null || req.getEmail().isBlank()) {
            throw new IllegalArgumentException("Укажите 'email' для проведения оплаты");
        }
        Subscription sub = billing.findSubscriptionByEmail(req.getEmail());
        double amount = sub.calculateBillingPrice();
        billing.processPaymentByEmail(req.getEmail());
        ctx.status(200).json(Map.of(
                "status", "PAID",
                "message", "Оплата для " + req.getEmail() + " успешно проведена",
                "chargedAmount", amount
        ));
    }
}