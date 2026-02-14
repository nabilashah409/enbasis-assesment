package com.example.app.config;

import com.example.app.repository.ProductMarketPriceRepository;
import com.example.app.service.MarketPriceSnapshotService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Refreshes per-product market prices from PricesAPI so the restock report compares our price to what others sell the same product for.
 */
@Component
@ConditionalOnProperty(name = "app.restock.enabled", havingValue = "true")
public class MarketPriceRefreshScheduler {

    private final MarketPriceSnapshotService marketPriceSnapshotService;
    private final ProductMarketPriceRepository productMarketPriceRepository;

    public MarketPriceRefreshScheduler(MarketPriceSnapshotService marketPriceSnapshotService,
                                       ProductMarketPriceRepository productMarketPriceRepository) {
        this.marketPriceSnapshotService = marketPriceSnapshotService;
        this.productMarketPriceRepository = productMarketPriceRepository;
    }

    /** Populate product market prices on first startup if none exist yet. */
    @EventListener(ApplicationReadyEvent.class)
    public void refreshIfEmpty() {
        if (productMarketPriceRepository.count() == 0) {
            try {
                marketPriceSnapshotService.refreshProductPricesFromApi();
            } catch (Exception ignored) { }
        }
    }

    @Scheduled(cron = "${app.restock.market-price-refresh-cron:0 0 2 * * *}")
    public void refreshMarketPrices() {
        try {
            marketPriceSnapshotService.refreshProductPricesFromApi();
        } catch (Exception ignored) {
            // Next run will retry
        }
    }
}
