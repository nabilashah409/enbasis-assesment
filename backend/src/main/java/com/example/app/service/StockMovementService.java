package com.example.app.service;

import com.example.app.dto.StockMovementResponse;
import com.example.app.entity.StockMovement;
import com.example.app.entity.StockMovementReason;
import com.example.app.entity.StoreProduct;
import com.example.app.entity.User;
import com.example.app.repository.StockMovementRepository;
import com.example.app.repository.StoreProductRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class StockMovementService {

    private static final Logger log = LoggerFactory.getLogger(StockMovementService.class);

    private final StockMovementRepository stockMovementRepository;
    private final StoreProductRepository storeProductRepository;
    private final CurrentUserService currentUserService;
    private final PermissionService permissionService;
    private final NotificationService notificationService;
    private final StoreAccessService storeAccessService;
    private final EmailService emailService;

    public StockMovementService(StockMovementRepository stockMovementRepository,
                                StoreProductRepository storeProductRepository,
                                CurrentUserService currentUserService,
                                PermissionService permissionService,
                                NotificationService notificationService,
                                StoreAccessService storeAccessService,
                                EmailService emailService) {
        this.stockMovementRepository = stockMovementRepository;
        this.storeProductRepository = storeProductRepository;
        this.currentUserService = currentUserService;
        this.permissionService = permissionService;
        this.notificationService = notificationService;
        this.storeAccessService = storeAccessService;
        this.emailService = emailService;
    }

    @Transactional
    public StockMovementResponse recordMovement(Long storeProductId, int quantityDelta, StockMovementReason reason) {
        User user = currentUserService.getCurrentUser();
        permissionService.requireCanManageStock(user);
        StoreProduct sp = storeProductRepository.findById(storeProductId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found"));
        storeAccessService.requireAccessToStore(user, sp.getStore().getId());
        int newStock = (sp.getStock() != null ? sp.getStock() : 0) + quantityDelta;
        if (newStock < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Stock would go negative");
        }
        sp.setStock(newStock);
        storeProductRepository.save(sp);

        int restockAt = sp.getRestockAt() != null ? sp.getRestockAt() : 10;
        if (newStock < restockAt) {
            try {
                notificationService.createForCurrentUser("LOW_STOCK",
                        "Low stock: " + sp.getProduct().getName(),
                        "Stock is " + newStock + ", threshold " + restockAt);
            } catch (Exception ignored) { }
            Long storeId = sp.getStore().getId();
            String storeName = sp.getStore().getName();
            String summary = "• " + sp.getProduct().getName() + " (stock: " + newStock + ", threshold: " + restockAt + ")";
            log.info("Stock update caused low stock (storeId={}, product={}), sending low-stock email", storeId, sp.getProduct().getName());
            try {
                emailService.sendLowStockAlert(storeId, storeName, List.of(summary));
            } catch (Exception e) {
                log.warn("Low-stock email failed after stock update (storeId={}): {}", storeId, e.getMessage());
            }
        }

        StockMovement movement = new StockMovement();
        movement.setStoreProduct(sp);
        movement.setQuantityDelta(quantityDelta);
        movement.setReason(reason);
        movement.setCreatedBy(user);
        movement = stockMovementRepository.save(movement);
        return StockMovementResponse.from(movement);
    }

    @Transactional
    public void recordMovementOnly(Long storeProductId, int quantityDelta, StockMovementReason reason) {
        User user = currentUserService.getCurrentUser();
        StoreProduct sp = storeProductRepository.findById(storeProductId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found"));
        storeAccessService.requireAccessToStore(user, sp.getStore().getId());
        StockMovement movement = new StockMovement();
        movement.setStoreProduct(sp);
        movement.setQuantityDelta(quantityDelta);
        movement.setReason(reason);
        movement.setCreatedBy(user);
        stockMovementRepository.save(movement);
    }

    @Transactional(readOnly = true)
    public List<StockMovementResponse> getHistory(Long storeProductId, int limit) {
        User user = currentUserService.getCurrentUser();
        StoreProduct sp = storeProductRepository.findById(storeProductId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found"));
        storeAccessService.requireAccessToStore(user, sp.getStore().getId());
        return stockMovementRepository.findByStoreProductIdOrderByCreatedAtDesc(storeProductId, PageRequest.of(0, Math.min(limit, 100)))
                .stream()
                .map(StockMovementResponse::from)
                .toList();
    }
}
