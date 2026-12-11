import billing.Billing;
import exception.DataAccessException;
import exception.InvalidSubscriptionException;
import exception.SubscriptionNotFoundException;
import io.javalin.Javalin;
import repository.SubscriptionRepository;
import service.impl.EmailNotification;
import web.SubscriptionController;

import java.util.Map;

public class TicketServiceWebApp {

    // !Та же файловая база, что в консольном Main и в JavaFX-версии
    private static final String JDBC_URL = "jdbc:h2:./data/ticketservice_db";
    private static final String DB_USER = "sa";
    private static final String DB_PASSWORD = "";

    public static void main(String[] args) {
        // 1. Инициализация слоев БД и бизнес-логики
        SubscriptionRepository repository = new SubscriptionRepository(JDBC_URL, DB_USER, DB_PASSWORD);
        repository.initDatabase();
        Billing billing = new Billing(new EmailNotification(), repository);
        SubscriptionController controller = new SubscriptionController(billing);

        // 2. Запуск веб-сервера Javalin на порту 8080
        Javalin app = Javalin.create(config -> {
            config.http.defaultContentType = "application/json; charset=utf-8";
        });

        // 3. Регистрация маршрутов (эндпоинтов)
        app.get("/api/subscriptions", controller::getAll);
        app.get("/api/subscriptions/vip", controller::getVip);
        app.post("/api/subscriptions", controller::create);
        app.post("/api/billing/pay", controller::pay);

        // 4. Глобальная обработка исключений (Exception Mapping)
        app.exception(InvalidSubscriptionException.class, (e, ctx) -> {
            ctx.status(400).json(Map.of("error", e.getMessage()));
        });
        app.exception(IllegalArgumentException.class, (e, ctx) -> {
            ctx.status(400).json(Map.of("error", e.getMessage()));
        });
        app.exception(SubscriptionNotFoundException.class, (e, ctx) -> {
            ctx.status(404).json(Map.of("error", e.getMessage()));
        });
        app.exception(DataAccessException.class, (e, ctx) -> {
            ctx.status(500).json(Map.of("error", "Ошибка базы данных: " + e.getMessage()));
        });
        app.exception(Exception.class, (e, ctx) -> {
            ctx.status(500).json(Map.of("error", "Внутренняя ошибка сервера: " + e.getMessage()));
        });

        app.start(8080);
        System.out.println("TicketService REST API запущен: http://localhost:8080/api/subscriptions");
    }
}