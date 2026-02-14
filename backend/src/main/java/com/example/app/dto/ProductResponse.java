package com.example.app.dto;

import com.example.app.entity.StoreProduct;

import java.math.BigDecimal;
import java.time.Instant;

public record ProductResponse(
        Long id, Long storeId, Long categoryId,
        String name, String description, BigDecimal price, Integer stock, String seller, Integer restockAt,
        String supplier, BigDecimal costPrice, Integer leadTimeDays,
        Boolean archived,
        Instant createdAt, Instant updatedAt
) {

    public static ProductResponse from(StoreProduct sp) {
        return new ProductResponse(
                sp.getId(), sp.getStore().getId(), sp.getCategory().getId(),
                sp.getProduct().getName(), sp.getProduct().getDescription(),
                sp.getPrice(), sp.getStock(), sp.getSeller(), sp.getRestockAt(),
                sp.getSupplier(), sp.getCostPrice(), sp.getLeadTimeDays(),
                sp.getArchivedAt() != null,
                sp.getCreatedAt(), sp.getUpdatedAt()
        );
    }
}
