package com.example.app.dto;

import com.example.app.entity.StockMovement;

import java.time.Instant;

public record StockMovementResponse(
        Long id,
        Long productId,
        int quantityDelta,
        String reason,
        Instant createdAt,
        String createdByUsername
) {
    public static StockMovementResponse from(StockMovement m) {
        return new StockMovementResponse(
                m.getId(),
                m.getStoreProduct().getId(),
                m.getQuantityDelta(),
                m.getReason().name(),
                m.getCreatedAt(),
                m.getCreatedBy() != null ? m.getCreatedBy().getUsername() : null
        );
    }
}
