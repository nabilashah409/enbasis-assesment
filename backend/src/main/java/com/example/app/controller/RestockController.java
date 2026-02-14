package com.example.app.controller;

import com.example.app.config.RestockNotificationScheduler;
import com.example.app.dto.RestockReportItem;
import com.example.app.service.CurrentUserService;
import com.example.app.service.MarketPriceSnapshotService;
import com.example.app.service.PermissionService;
import com.example.app.service.RestockService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/restock")
public class RestockController {

    private final RestockService restockService;
    private final MarketPriceSnapshotService marketPriceSnapshotService;
    private final PermissionService permissionService;
    private final CurrentUserService currentUserService;
    private final RestockNotificationScheduler restockNotificationScheduler;

    public RestockController(RestockService restockService,
                             MarketPriceSnapshotService marketPriceSnapshotService,
                             PermissionService permissionService,
                             CurrentUserService currentUserService,
                             @Autowired(required = false) RestockNotificationScheduler restockNotificationScheduler) {
        this.restockService = restockService;
        this.marketPriceSnapshotService = marketPriceSnapshotService;
        this.permissionService = permissionService;
        this.currentUserService = currentUserService;
        this.restockNotificationScheduler = restockNotificationScheduler;
    }

    @GetMapping("/report")
    public List<RestockReportItem> report(@RequestParam(required = false) Long storeId) {
        return restockService.getReport(storeId);
    }

    @GetMapping(value = "/report/csv", produces = "text/csv")
    public ResponseEntity<String> reportCsv(@RequestParam(required = false) Long storeId) {
        List<RestockReportItem> items = restockService.getReport(storeId);
        String csv = restockService.exportReportCsv(items);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentDispositionFormData("attachment", "restock-report.csv");
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("text/csv"))
                .headers(headers)
                .body(csv);
    }

    /** Run the market price refresh once now (per-product from PricesAPI). Requires OWNER or MANAGER. */
    @PostMapping("/refresh-prices")
    public ResponseEntity<Map<String, Object>> refreshPrices() {
        permissionService.requireCanManageStock(currentUserService.getCurrentUser());
        marketPriceSnapshotService.refreshProductPricesFromApi();
        return ResponseEntity.ok(Map.of("ok", true, "message", "Product market prices refreshed from PricesAPI."));
    }

    /** Trigger low-stock notifications once now (same as the scheduled job). Use for testing emails. Requires OWNER or MANAGER. */
    @PostMapping("/send-low-stock-notifications")
    public ResponseEntity<Map<String, Object>> sendLowStockNotifications() {
        permissionService.requireCanManageStock(currentUserService.getCurrentUser());
        if (restockNotificationScheduler == null) {
            return ResponseEntity.ok(Map.of("ok", false, "message", "Low-stock notifications are disabled (app.notifications.low-stock-enabled=false)."));
        }
        restockNotificationScheduler.sendLowStockNotifications();
        return ResponseEntity.ok(Map.of("ok", true, "message", "Low-stock notifications sent (if any items were below threshold)."));
    }

    /** Simulate dummy sales: randomly reduce stock on up to 5 products (for testing low-stock emails). Requires OWNER or MANAGER. */
    @PostMapping("/simulate-sales")
    public ResponseEntity<Map<String, Object>> simulateSales() {
        List<Map<String, Object>> items = restockService.simulateDummySales();
        return ResponseEntity.ok(Map.of("ok", true, "updated", items.size(), "items", items));
    }
}
