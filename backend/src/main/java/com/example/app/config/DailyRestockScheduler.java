package com.example.app.config;

import com.example.app.dto.RestockReportItem;
import com.example.app.repository.UserRepository;
import com.example.app.service.NotificationService;
import com.example.app.service.RestockService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Sends a daily restock snapshot notification to all users when enabled (app.notifications.daily-restock=true).
 */
@Component
@ConditionalOnProperty(name = "app.notifications.daily-restock", havingValue = "true")
public class DailyRestockScheduler {

    private final RestockService restockService;
    private final NotificationService notificationService;
    private final UserRepository userRepository;

    public DailyRestockScheduler(RestockService restockService, NotificationService notificationService,
                                 UserRepository userRepository) {
        this.restockService = restockService;
        this.notificationService = notificationService;
        this.userRepository = userRepository;
    }

    @Scheduled(cron = "${app.notifications.daily-restock-cron:0 0 8 * * *}")
    public void sendDailySnapshot() {
        List<RestockReportItem> report;
        try {
            report = restockService.getReportOnly(null);
        } catch (Exception e) {
            return;
        }
        long lowStock = report.stream().filter(RestockReportItem::restockSoon).count();
        long underpriced = report.stream().filter(r -> "UNDERPRICED".equals(r.priceFlag())).count();
        long overpriced = report.stream().filter(r -> "OVERPRICED".equals(r.priceFlag())).count();
        String title = "Daily Restock Report";
        String body = String.format("Low stock: %d | Underpriced: %d | Overpriced: %d", lowStock, underpriced, overpriced);
        userRepository.findAll().forEach(user -> {
            try {
                notificationService.create(user.getId(), "DAILY_RESTOCK", title, body);
            } catch (Exception ignored) { }
        });
    }
}
