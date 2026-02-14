package com.example.app.service;

import com.example.app.dto.RestockReportItem;
import com.example.app.entity.PriceHistory;
import com.example.app.entity.StockMovementReason;
import com.example.app.entity.StoreProduct;
import com.example.app.repository.PriceHistoryRepository;
import com.example.app.repository.StockMovementRepository;
import com.example.app.repository.StoreProductRepository;
import com.example.app.service.StoreAccessService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.*;

@Service
public class RestockService {

    private static final double PRICE_TOLERANCE = 0.15;
    private static final int FORECAST_DAYS_LOOKBACK = 30;

    private final StoreProductRepository storeProductRepository;
    private final MarketPriceSnapshotService marketPriceSnapshotService;
    private final PriceHistoryRepository priceHistoryRepository;
    private final StockMovementRepository stockMovementRepository;
    private final StockMovementService stockMovementService;
    private final PermissionService permissionService;
    private final NotificationService notificationService;
    private final CurrentUserService currentUserService;
    private final StoreAccessService storeAccessService;

    public RestockService(StoreProductRepository storeProductRepository,
                          MarketPriceSnapshotService marketPriceSnapshotService,
                          PriceHistoryRepository priceHistoryRepository,
                          StockMovementRepository stockMovementRepository,
                          StockMovementService stockMovementService,
                          PermissionService permissionService,
                          NotificationService notificationService,
                          CurrentUserService currentUserService,
                          StoreAccessService storeAccessService) {
        this.storeProductRepository = storeProductRepository;
        this.marketPriceSnapshotService = marketPriceSnapshotService;
        this.priceHistoryRepository = priceHistoryRepository;
        this.stockMovementRepository = stockMovementRepository;
        this.stockMovementService = stockMovementService;
        this.permissionService = permissionService;
        this.notificationService = notificationService;
        this.currentUserService = currentUserService;
        this.storeAccessService = storeAccessService;
    }

    @Value("${app.restock.enabled:true}")
    private boolean restockApiEnabled;

    @Transactional
    public List<RestockReportItem> getReport(Long storeId) {
        List<StoreProduct> products = listActiveProducts(storeId);
        Map<Long, BigDecimal> marketPricesByProduct = restockApiEnabled
                ? marketPriceSnapshotService.getMarketPricesByProduct()
                : Map.of();
        List<RestockReportItem> items = products.stream()
                .map(p -> toReportItem(p, marketPricesByProduct))
                .toList();
        if (!marketPricesByProduct.isEmpty()) {
            recordPriceHistory(products, marketPricesByProduct);
        }
        return items;
    }

    @Transactional(readOnly = true)
    public List<RestockReportItem> getReportOnly(Long storeId) {
        List<StoreProduct> products = listActiveProducts(storeId);
        Map<Long, BigDecimal> marketPricesByProduct = restockApiEnabled
                ? marketPriceSnapshotService.getMarketPricesByProduct()
                : Map.of();
        return products.stream()
                .map(p -> toReportItem(p, marketPricesByProduct))
                .toList();
    }

    private List<StoreProduct> listActiveProducts(Long storeId) {
        var user = currentUserService.getCurrentUser();
        if (storeId != null) {
            storeAccessService.requireAccessToStore(user, storeId);
            return storeProductRepository.findByStoreIdAndArchivedAtIsNullOrderByUpdatedAtDesc(storeId);
        }
        java.util.Set<Long> allowedStoreIds = new java.util.HashSet<>(storeAccessService.getAccessibleStoreIds(user));
        return storeProductRepository.findByArchivedAtIsNullOrderByUpdatedAtDesc().stream()
                .filter(p -> allowedStoreIds.contains(p.getStore().getId()))
                .toList();
    }

    private void recordPriceHistory(List<StoreProduct> products, Map<Long, BigDecimal> marketPricesByProduct) {
        Instant now = Instant.now();
        for (StoreProduct p : products) {
            if (p.getPrice() == null) continue;
            Long productId = p.getProduct() != null ? p.getProduct().getId() : null;
            BigDecimal market = productId != null ? marketPricesByProduct.get(productId) : null;
            var prevOpt = priceHistoryRepository.findFirstByStoreProductIdOrderByRecordedAtDesc(p.getId());
            if (market != null && prevOpt.isPresent() && prevOpt.get().getMarketPrice() != null) {
                BigDecimal prevMarket = prevOpt.get().getMarketPrice();
                double pct = 1 - market.doubleValue() / prevMarket.doubleValue();
                if (pct >= 0.10) {
                    try {
                        notificationService.createForCurrentUser("PRICE_ALERT",
                                "Competitor dropped price " + String.format("%.0f", pct * 100) + "%: " + p.getProduct().getName(),
                                "Market price was " + prevMarket + ", now " + market);
                    } catch (Exception ignored) { }
                }
            }
            PriceHistory ph = new PriceHistory();
            ph.setStoreProduct(p);
            ph.setOurPrice(p.getPrice());
            ph.setMarketPrice(market);
            ph.setRecordedAt(now);
            priceHistoryRepository.save(ph);
        }
    }

    private RestockReportItem toReportItem(StoreProduct p, Map<Long, BigDecimal> marketPricesByProduct) {
        int restockAt = p.getRestockAt() != null ? p.getRestockAt() : 10;
        int stock = p.getStock() != null ? p.getStock() : 0;
        boolean restockSoon = stock < restockAt;

        int suggestedOrderQty = Math.max(0, restockAt * 2 - stock);

        Integer leadTimeDays = p.getLeadTimeDays();
        Instant estimatedArrivalAt = null;
        if (leadTimeDays != null && leadTimeDays >= 0) {
            estimatedArrivalAt = Instant.now().plusSeconds(leadTimeDays * 86400L);
        }

        Integer estimatedDaysUntilOutOfStock = estimateDaysUntilOutOfStock(p.getId(), stock);

        BigDecimal marketPrice = null;
        String priceFlag = "NO_DATA";
        Long productId = p.getProduct() != null ? p.getProduct().getId() : null;
        if (productId != null) {
            marketPrice = marketPricesByProduct.get(productId);
            if (marketPrice != null && p.getPrice() != null) {
                double diff = p.getPrice().doubleValue() - marketPrice.doubleValue();
                double pct = marketPrice.doubleValue() == 0 ? 0 : diff / marketPrice.doubleValue();
                if (pct < -PRICE_TOLERANCE) priceFlag = "UNDERPRICED";
                else if (pct > PRICE_TOLERANCE) priceFlag = "OVERPRICED";
                else priceFlag = "FAIR";
            }
        }

        return new RestockReportItem(
                p.getStore().getId(),
                p.getStore().getName(),
                p.getId(),
                p.getProduct().getName(),
                p.getPrice(),
                stock,
                restockAt,
                restockSoon,
                marketPrice,
                priceFlag,
                suggestedOrderQty,
                leadTimeDays,
                estimatedArrivalAt,
                estimatedDaysUntilOutOfStock
        );
    }

    private Integer estimateDaysUntilOutOfStock(Long storeProductId, int currentStock) {
        if (currentStock <= 0) return 0;
        Instant since = Instant.now().minusSeconds(FORECAST_DAYS_LOOKBACK * 86400L);
        List<com.example.app.entity.StockMovement> movements = stockMovementRepository.findByStoreProductIdOrderByCreatedAtDesc(storeProductId).stream()
                .filter(m -> m.getCreatedAt() != null && m.getCreatedAt().isAfter(since))
                .limit(500)
                .toList();
        int totalDelta = movements.stream().mapToInt(com.example.app.entity.StockMovement::getQuantityDelta).sum();
        if (totalDelta >= 0) return null;
        double avgDailyDecrease = -totalDelta / (double) FORECAST_DAYS_LOOKBACK;
        if (avgDailyDecrease <= 0) return null;
        int days = (int) Math.ceil(currentStock / avgDailyDecrease);
        return Math.max(0, days);
    }

    public String exportReportCsv(List<RestockReportItem> items) {
        StringBuilder sb = new StringBuilder();
        sb.append("storeId,storeName,productId,productName,ourPrice,stock,restockAt,restockSoon,marketPrice,priceFlag,suggestedOrderQty,leadTimeDays,estimatedArrivalAt,estimatedDaysUntilOutOfStock\n");
        for (RestockReportItem r : items) {
            sb.append(r.storeId() != null ? r.storeId() : "").append(",");
            sb.append(escapeCsv(r.storeName())).append(",");
            sb.append(escapeCsv(r.productId())).append(",");
            sb.append(escapeCsv(r.productName())).append(",");
            sb.append(r.ourPrice() != null ? r.ourPrice() : "").append(",");
            sb.append(r.stock() != null ? r.stock() : "").append(",");
            sb.append(r.restockAt() != null ? r.restockAt() : "").append(",");
            sb.append(r.restockSoon()).append(",");
            sb.append(r.marketPrice() != null ? r.marketPrice() : "").append(",");
            sb.append(escapeCsv(r.priceFlag())).append(",");
            sb.append(r.suggestedOrderQty() != null ? r.suggestedOrderQty() : "").append(",");
            sb.append(r.leadTimeDays() != null ? r.leadTimeDays() : "").append(",");
            sb.append(r.estimatedArrivalAt() != null ? r.estimatedArrivalAt().toString() : "").append(",");
            sb.append(r.estimatedDaysUntilOutOfStock() != null ? r.estimatedDaysUntilOutOfStock() : "").append("\n");
        }
        return sb.toString();
    }

    private static String escapeCsv(Object o) {
        if (o == null) return "";
        String s = o.toString();
        if (s.contains(",") || s.contains("\"") || s.contains("\n")) {
            return "\"" + s.replace("\"", "\"\"") + "\"";
        }
        return s;
    }

    /**
     * Simulates dummy sales by randomly reducing stock on up to 5 products (for testing low-stock flow).
     * Requires current user to have stock management permission.
     */
    @Transactional
    public List<Map<String, Object>> simulateDummySales() {
        permissionService.requireCanManageStock(currentUserService.getCurrentUser());
        List<StoreProduct> active = listActiveProducts(null).stream()
                .filter(p -> p.getStock() != null && p.getStock() > 0)
                .toList();
        if (active.isEmpty()) {
            return List.of();
        }
        List<StoreProduct> shuffled = new ArrayList<>(active);
        Collections.shuffle(shuffled);
        int max = Math.min(5, shuffled.size());
        Random rnd = new Random();
        List<Map<String, Object>> result = new ArrayList<>();
        for (int i = 0; i < max; i++) {
            StoreProduct p = shuffled.get(i);
            int stock = p.getStock();
            int reduce = 1 + rnd.nextInt(Math.min(stock, 5));
            try {
                stockMovementService.recordMovement(p.getId(), -reduce, StockMovementReason.SALE);
                StoreProduct updated = storeProductRepository.findById(p.getId()).orElse(p);
                result.add(Map.<String, Object>of(
                        "productName", p.getProduct().getName(),
                        "storeName", p.getStore().getName(),
                        "reducedBy", reduce,
                        "newStock", updated.getStock()
                ));
            } catch (Exception ignored) {
                // skip if e.g. stock would go negative
            }
        }
        return result;
    }
}
