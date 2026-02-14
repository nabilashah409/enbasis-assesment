package com.example.app.service;

import com.example.app.dto.ProductRequest;
import com.example.app.dto.ProductResponse;
import com.example.app.entity.Category;
import com.example.app.entity.ProductCatalog;
import com.example.app.entity.StockMovementReason;
import com.example.app.entity.Store;
import com.example.app.entity.StoreProduct;
import com.example.app.entity.User;
import com.example.app.repository.CategoryRepository;
import com.example.app.repository.ProductCatalogRepository;
import com.example.app.repository.StoreProductRepository;
import com.example.app.repository.StoreRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class ProductService {

    private final StoreProductRepository storeProductRepository;
    private final ProductCatalogRepository productCatalogRepository;
    private final StoreRepository storeRepository;
    private final CategoryRepository categoryRepository;
    private final CurrentUserService currentUserService;
    private final PermissionService permissionService;
    private final StockMovementService stockMovementService;
    private final StoreAccessService storeAccessService;

    public ProductService(StoreProductRepository storeProductRepository,
                          ProductCatalogRepository productCatalogRepository,
                          StoreRepository storeRepository,
                          CategoryRepository categoryRepository,
                          CurrentUserService currentUserService,
                          PermissionService permissionService,
                          StockMovementService stockMovementService,
                          StoreAccessService storeAccessService) {
        this.storeProductRepository = storeProductRepository;
        this.productCatalogRepository = productCatalogRepository;
        this.storeRepository = storeRepository;
        this.categoryRepository = categoryRepository;
        this.currentUserService = currentUserService;
        this.permissionService = permissionService;
        this.stockMovementService = stockMovementService;
        this.storeAccessService = storeAccessService;
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> findByIds(Long storeId, Long categoryId, boolean includeArchived) {
        storeAccessService.requireAccessToStore(currentUserService.getCurrentUser(), storeId);
        List<StoreProduct> list;
        if (Boolean.TRUE.equals(includeArchived)) {
            list = categoryId != null
                    ? storeProductRepository.findByStoreIdAndCategoryIdOrderByUpdatedAtDesc(storeId, categoryId)
                    : storeProductRepository.findByStoreIdOrderByUpdatedAtDesc(storeId);
        } else {
            list = categoryId != null
                    ? storeProductRepository.findByStoreIdAndCategoryIdAndArchivedAtIsNullOrderByUpdatedAtDesc(storeId, categoryId)
                    : storeProductRepository.findByStoreIdAndArchivedAtIsNullOrderByUpdatedAtDesc(storeId);
        }
        return list.stream().map(ProductResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public ProductResponse findById(Long id) {
        StoreProduct sp = storeProductRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found"));
        storeAccessService.requireAccessToStore(currentUserService.getCurrentUser(), sp.getStore().getId());
        return ProductResponse.from(sp);
    }

    @Transactional
    public ProductResponse create(ProductRequest request) {
        User user = currentUserService.getCurrentUser();
        permissionService.requireCanManageProducts(user);
        storeAccessService.requireAccessToStore(user, request.storeId());
        Store store = storeRepository.findById(request.storeId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Store not found"));
        Category category = categoryRepository.findById(request.categoryId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Category not found"));
        if (!category.getStore().getId().equals(store.getId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Category does not belong to store");
        }

        ProductCatalog catalog;
        if (request.productCatalogId() != null) {
            catalog = productCatalogRepository.findById(request.productCatalogId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product catalog not found"));
            final Long catalogId = catalog.getId();
            if (storeProductRepository.findByStoreIdOrderByUpdatedAtDesc(store.getId()).stream()
                    .anyMatch(sp -> sp.getProduct().getId().equals(catalogId))) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Store already has this product");
            }
        } else {
            if (request.name() == null || request.name().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Name is required when creating a new product");
            }
            catalog = new ProductCatalog();
            catalog.setName(request.name().trim());
            catalog.setDescription(request.description() != null ? request.description().trim() : null);
            catalog = productCatalogRepository.save(catalog);
        }

        StoreProduct sp = new StoreProduct();
        sp.setStore(store);
        sp.setProduct(catalog);
        sp.setCategory(category);
        sp.setPrice(request.price());
        int initialStock = request.stock() != null ? request.stock() : 0;
        sp.setStock(initialStock);
        sp.setSeller(request.seller() != null ? request.seller().trim() : null);
        sp.setRestockAt(request.restockAt());
        sp.setSupplier(request.supplier() != null ? request.supplier().trim() : null);
        sp.setCostPrice(request.costPrice());
        sp.setLeadTimeDays(request.leadTimeDays());
        sp = storeProductRepository.save(sp);
        return ProductResponse.from(sp);
    }

    @Transactional
    public ProductResponse update(Long id, ProductRequest request) {
        User user = currentUserService.getCurrentUser();
        permissionService.requireCanManageProducts(user);
        StoreProduct sp = storeProductRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found"));
        storeAccessService.requireAccessToStore(user, sp.getStore().getId());
        if (sp.getArchivedAt() != null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot edit archived product");
        }
        int oldStock = sp.getStock() != null ? sp.getStock() : 0;
        int newStock = request.stock() != null ? request.stock() : 0;
        if (request.name() != null && !request.name().isBlank()) {
            sp.getProduct().setName(request.name().trim());
            sp.getProduct().setDescription(request.description() != null ? request.description().trim() : null);
            productCatalogRepository.save(sp.getProduct());
        }
        sp.setPrice(request.price());
        sp.setStock(newStock);
        sp.setSeller(request.seller() != null ? request.seller().trim() : null);
        sp.setRestockAt(request.restockAt());
        sp.setSupplier(request.supplier() != null ? request.supplier().trim() : null);
        sp.setCostPrice(request.costPrice());
        sp.setLeadTimeDays(request.leadTimeDays());
        sp = storeProductRepository.save(sp);
        int delta = newStock - oldStock;
        if (delta != 0) {
            stockMovementService.recordMovementOnly(sp.getId(), delta, StockMovementReason.CORRECTION);
        }
        return ProductResponse.from(sp);
    }

    @Transactional
    public void archive(Long id) {
        User user = currentUserService.getCurrentUser();
        permissionService.requireCanManageProducts(user);
        StoreProduct sp = storeProductRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found"));
        storeAccessService.requireAccessToStore(user, sp.getStore().getId());
        if (sp.getArchivedAt() != null) {
            return;
        }
        sp.setArchivedAt(java.time.Instant.now());
        storeProductRepository.save(sp);
    }

    @Transactional
    public void delete(Long id) {
        archive(id);
    }

    @Transactional
    public int bulkUpdatePrice(List<Long> storeProductIds, java.math.BigDecimal price) {
        User user = currentUserService.getCurrentUser();
        permissionService.requireCanManageProducts(user);
        int count = 0;
        for (Long id : storeProductIds) {
            StoreProduct sp = storeProductRepository.findById(id).orElse(null);
            if (sp != null && sp.getArchivedAt() == null) {
                storeAccessService.requireAccessToStore(user, sp.getStore().getId());
                sp.setPrice(price);
                storeProductRepository.save(sp);
                count++;
            }
        }
        return count;
    }

    @Transactional
    public int bulkAdjustStock(List<Long> storeProductIds, int quantityDelta, StockMovementReason reason) {
        User user = currentUserService.getCurrentUser();
        permissionService.requireCanManageStock(user);
        int count = 0;
        for (Long id : storeProductIds) {
            try {
                StoreProduct sp = storeProductRepository.findById(id).orElse(null);
                if (sp != null) {
                    storeAccessService.requireAccessToStore(user, sp.getStore().getId());
                    stockMovementService.recordMovement(id, quantityDelta, reason);
                    count++;
                }
            } catch (Exception ignored) { }
        }
        return count;
    }
}
