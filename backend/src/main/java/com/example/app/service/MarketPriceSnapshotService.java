package com.example.app.service;

import com.example.app.entity.CategoryMarketPrice;
import com.example.app.entity.ProductCatalog;
import com.example.app.entity.ProductMarketPrice;
import com.example.app.repository.CategoryMarketPriceRepository;
import com.example.app.repository.ProductCatalogRepository;
import com.example.app.repository.ProductMarketPriceRepository;
import com.example.app.repository.StoreProductRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Serves market prices from the database (refreshed by scheduler).
 * Product-level: compare our price to what other sellers list for the same product.
 */
@Service
public class MarketPriceSnapshotService {

    private static final Logger log = LoggerFactory.getLogger(MarketPriceSnapshotService.class);

    private final CategoryMarketPriceRepository repository;
    private final ProductMarketPriceRepository productMarketPriceRepository;
    private final ProductCatalogRepository productCatalogRepository;
    private final StoreProductRepository storeProductRepository;
    private final PricesApiMarketDataClient pricesApiClient;

    public MarketPriceSnapshotService(CategoryMarketPriceRepository repository,
                                      ProductMarketPriceRepository productMarketPriceRepository,
                                      ProductCatalogRepository productCatalogRepository,
                                      StoreProductRepository storeProductRepository,
                                      PricesApiMarketDataClient pricesApiClient) {
        this.repository = repository;
        this.productMarketPriceRepository = productMarketPriceRepository;
        this.productCatalogRepository = productCatalogRepository;
        this.storeProductRepository = storeProductRepository;
        this.pricesApiClient = pricesApiClient;
    }

    /**
     * Returns product id -> market price from DB. Used by restock report for per-product comparison.
     */
    @Transactional(readOnly = true)
    public Map<Long, BigDecimal> getMarketPricesByProduct() {
        List<ProductMarketPrice> rows = productMarketPriceRepository.findAllByOrderByProductId();
        Map<Long, BigDecimal> result = new HashMap<>();
        for (ProductMarketPrice row : rows) {
            if (row.getPrice() != null) result.put(row.getProductId(), row.getPrice());
        }
        return result;
    }

    /**
     * Fetches market price per product from PricesAPI (search by product name) and saves to DB.
     * Only refreshes products that appear in active (non-archived) store products.
     */
    @Transactional
    public void refreshProductPricesFromApi() {
        List<Long> productIds = storeProductRepository.findDistinctProductIdsWithActiveStock();
        if (productIds.isEmpty()) return;
        List<ProductCatalog> products = productCatalogRepository.findAllById(productIds);
        int updated = 0;
        for (ProductCatalog product : products) {
            String name = product.getName();
            if (name == null || name.isBlank()) continue;
            try {
                BigDecimal price = pricesApiClient.fetchMarketPriceForProduct(name);
                if (price != null && price.compareTo(BigDecimal.ZERO) > 0) {
                    ProductMarketPrice row = productMarketPriceRepository.findById(product.getId())
                            .orElse(new ProductMarketPrice());
                    row.setProductId(product.getId());
                    row.setPrice(price);
                    row.setCurrency("USD");
                    productMarketPriceRepository.save(row);
                    updated++;
                }
                Thread.sleep(250);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            } catch (Exception e) {
                log.debug("Could not fetch market price for product {}: {}", name, e.getMessage());
            }
        }
        log.info("Refreshed product market prices: {} updated of {} products", updated, products.size());
    }

    @Transactional(readOnly = true)
    public Map<String, BigDecimal> getMarketPricesByCategory() {
        List<CategoryMarketPrice> rows = repository.findAllByOrderByCategoryName();
        Map<String, BigDecimal> result = new HashMap<>();
        for (CategoryMarketPrice row : rows) {
            if (row.getPrice() != null) result.put(row.getCategoryName(), row.getPrice());
        }
        return result;
    }

    @Transactional
    public void refreshFromApi() {
        Map<String, BigDecimal> fresh = pricesApiClient.fetchMarketPricesByCategory();
        if (fresh.isEmpty()) return;
        for (Map.Entry<String, BigDecimal> e : fresh.entrySet()) {
            CategoryMarketPrice row = repository.findById(e.getKey()).orElse(new CategoryMarketPrice());
            row.setCategoryName(e.getKey());
            row.setPrice(e.getValue());
            row.setCurrency("USD");
            repository.save(row);
        }
    }
}
