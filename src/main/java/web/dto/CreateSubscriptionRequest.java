package web.dto;

import lombok.Data;
import lombok.NoArgsConstructor;
import model.FanZonePass;

import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
public class CreateSubscriptionRequest {
    private String email;
    private String phone;
    private String ownerName;
    private String type;
    // !Тариф концерта (DANCE_FLOOR / FAN_ZONE / VIP_LOGE) вместо planName стриминга
    private String tier;
    private double basePrice;
    private int licensesCount = 1;
    // !Пропуска в фан-зону вместо абстрактных опций
    private List<FanZonePass> options = new ArrayList<>();
}