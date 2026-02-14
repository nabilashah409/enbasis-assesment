package com.example.app.dto;

import com.example.app.entity.RestockOrder;
import com.example.app.entity.RestockOrderLine;

import java.time.Instant;
import java.util.List;

public record RestockOrderResponse(
        Long id,
        Long storeId,
        String storeName,
        String status,
        Instant expectedDeliveryAt,
        Instant deliveredAt,
        String notes,
        Instant createdAt,
        Long createdById,
        String createdByUsername,
        List<RestockOrderLineDto> lines
) {
    public static RestockOrderResponse from(RestockOrder o) {
        List<RestockOrderLineDto> lineDtos = o.getLines().stream()
                .map(line -> new RestockOrderLineDto(
                        line.getId(),
                        line.getStoreProduct().getId(),
                        line.getStoreProduct().getProduct().getName(),
                        line.getQuantity(),
                        line.getReceivedQuantity()
                ))
                .toList();
        return new RestockOrderResponse(
                o.getId(),
                o.getStore().getId(),
                o.getStore().getName(),
                o.getStatus().name(),
                o.getExpectedDeliveryAt(),
                o.getDeliveredAt(),
                o.getNotes(),
                o.getCreatedAt(),
                o.getCreatedBy() != null ? o.getCreatedBy().getId() : null,
                o.getCreatedBy() != null ? o.getCreatedBy().getUsername() : null,
                lineDtos
        );
    }
}
