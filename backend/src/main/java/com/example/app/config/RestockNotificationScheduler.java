package com.example.app.config;

import com.example.app.dto.RestockReportItem;
import com.example.app.entity.RestockOrder;
import com.example.app.entity.User;
import com.example.app.repository.RestockOrderRepository;
import com.example.app.service.EmailService;
import com.example.app.service.NotificationService;
import com.example.app.service.RestockService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Sends in-app and optional email notifications when stock is low or a restock order is delayed.
 * Runs on a schedule (e.g. 8am); stock updates do not trigger immediate email.
 */
@Component
@ConditionalOnProperty(name = "app.notifications.low-stock-enabled", havingValue = "true", matchIfMissing = true)
public class RestockNotificationScheduler {

    private static final Logger log = LoggerFactory.getLogger(RestockNotificationScheduler.class);
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd").withZone(ZoneId.systemDefault());

    private final RestockService restockService;
    private final NotificationService notificationService;
    private final EmailService emailService;
    private final RestockOrderRepository restockOrderRepository;

    public RestockNotificationScheduler(RestockService restockService,
                                        NotificationService notificationService,
                                        EmailService emailService,
                                        RestockOrderRepository restockOrderRepository) {
        this.restockService = restockService;
        this.notificationService = notificationService;
        this.emailService = emailService;
        this.restockOrderRepository = restockOrderRepository;
    }

    @Scheduled(cron = "${app.notifications.low-stock-cron:0 0 8 * * *}")
    public void sendLowStockNotifications() {
        List<RestockReportItem> report;
        try {
            report = restockService.getReportOnly(null);
        } catch (Exception e) {
            return;
        }
        List<RestockReportItem> lowStock = report.stream().filter(RestockReportItem::restockSoon).toList();
        if (lowStock.isEmpty()) return;

        log.info("Low-stock notification job: {} items below threshold, sending in-app and email (if enabled)", lowStock.size());
        Map<Long, List<RestockReportItem>> byStore = lowStock.stream()
                .collect(Collectors.groupingBy(RestockReportItem::storeId));
        for (var e : byStore.entrySet()) {
            Long storeId = e.getKey();
            List<RestockReportItem> items = e.getValue();
            String storeName = items.isEmpty() ? "Store" : items.get(0).storeName();
            List<String> summaries = items.stream()
                    .map(r -> "• " + r.productName() + " (stock: " + r.stock() + ", threshold: " + r.restockAt() + ")")
                    .toList();
            String title = "Low stock: " + storeName;
            String body = String.join("\n", summaries);
            notifyStoreRecipients(storeId, "LOW_STOCK", title, body);
            emailService.sendLowStockAlert(storeId, storeName, summaries);
        }
    }

    @Scheduled(cron = "${app.notifications.delayed-order-cron:0 0 9 * * *}")
    public void sendDelayedOrderNotifications() {
        List<RestockOrder.RestockOrderStatus> open = List.of(
                RestockOrder.RestockOrderStatus.PENDING,
                RestockOrder.RestockOrderStatus.CONFIRMED,
                RestockOrder.RestockOrderStatus.SHIPPED
        );
        List<RestockOrder> delayed;
        try {
            delayed = restockOrderRepository.findByStatusInAndExpectedDeliveryAtBefore(open, Instant.now());
        } catch (Exception e) {
            return;
        }
        for (RestockOrder order : delayed) {
            Long storeId = order.getStore().getId();
            String storeName = order.getStore().getName();
            String expectedStr = order.getExpectedDeliveryAt() != null
                    ? DATE_FMT.format(order.getExpectedDeliveryAt())
                    : "unknown";
            String title = "Restock order delayed: " + storeName;
            String body = "Order #" + order.getId() + " was expected by " + expectedStr + " but has not been delivered.";
            notifyStoreRecipients(storeId, "RESTOCK_DELAYED", title, body);
            emailService.sendDelayedOrderAlert(storeId, storeName, order.getId(), expectedStr);
        }
    }

    private void notifyStoreRecipients(Long storeId, String type, String title, String body) {
        List<User> recipients = emailService.getNotificationRecipientsForStore(storeId);
        for (User u : recipients) {
            try {
                notificationService.create(u.getId(), type, title, body);
            } catch (Exception ignored) {
            }
        }
    }
}
