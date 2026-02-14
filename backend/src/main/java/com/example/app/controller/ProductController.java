package com.example.app.controller;

import com.example.app.dto.BulkPriceRequest;
import com.example.app.dto.BulkStockRequest;
import com.example.app.dto.PriceHistoryResponse;
import com.example.app.dto.ProductRequest;
import com.example.app.dto.ProductResponse;
import com.example.app.dto.StockAdjustRequest;
import com.example.app.dto.StockMovementResponse;
import com.example.app.entity.StockMovementReason;
import com.example.app.service.PriceHistoryService;
import com.example.app.service.ProductService;
import com.example.app.service.StockMovementService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/products")
public class ProductController {

    private final ProductService productService;
    private final StockMovementService stockMovementService;
    private final PriceHistoryService priceHistoryService;

    public ProductController(ProductService productService, StockMovementService stockMovementService,
                             PriceHistoryService priceHistoryService) {
        this.productService = productService;
        this.stockMovementService = stockMovementService;
        this.priceHistoryService = priceHistoryService;
    }

    @GetMapping
    public List<ProductResponse> list(@RequestParam Long storeId,
                                     @RequestParam(required = false) Long categoryId,
                                     @RequestParam(required = false, defaultValue = "false") boolean includeArchived) {
        return productService.findByIds(storeId, categoryId, includeArchived);
    }

    @GetMapping("/{id}")
    public ProductResponse get(@PathVariable Long id) {
        return productService.findById(id);
    }

    @PostMapping
    public ResponseEntity<ProductResponse> create(@Valid @RequestBody ProductRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(productService.create(request));
    }

    @PutMapping("/{id}")
    public ProductResponse update(@PathVariable Long id, @Valid @RequestBody ProductRequest request) {
        return productService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        productService.archive(id);
    }

    @GetMapping("/{id}/stock-history")
    public List<StockMovementResponse> stockHistory(@PathVariable Long id,
                                                    @RequestParam(defaultValue = "50") int limit) {
        return stockMovementService.getHistory(id, limit);
    }

    @GetMapping("/{id}/price-history")
    public List<PriceHistoryResponse> priceHistory(@PathVariable Long id,
                                                   @RequestParam(defaultValue = "30") int limit) {
        return priceHistoryService.getHistory(id, limit);
    }

    @PostMapping("/{id}/stock")
    public ResponseEntity<StockMovementResponse> adjustStock(@PathVariable Long id,
                                                            @Valid @RequestBody StockAdjustRequest request) {
        StockMovementReason reason = StockMovementReason.valueOf(request.reason().toUpperCase());
        return ResponseEntity.ok(stockMovementService.recordMovement(id, request.quantityDelta(), reason));
    }

    @PatchMapping("/bulk/price")
    public java.util.Map<String, Object> bulkUpdatePrice(@Valid @RequestBody BulkPriceRequest request) {
        int updated = productService.bulkUpdatePrice(request.productIds(), request.price());
        return java.util.Map.of("updated", updated);
    }

    @PatchMapping("/bulk/stock")
    public java.util.Map<String, Object> bulkAdjustStock(@Valid @RequestBody BulkStockRequest request) {
        StockMovementReason reason = StockMovementReason.valueOf(request.reason().toUpperCase());
        int updated = productService.bulkAdjustStock(request.productIds(), request.quantityDelta(), reason);
        return java.util.Map.of("updated", updated);
    }
}
