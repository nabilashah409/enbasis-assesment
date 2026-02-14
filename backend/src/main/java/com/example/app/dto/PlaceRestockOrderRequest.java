package com.example.app.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.time.Instant;
import java.util.List;

public record PlaceRestockOrderRequest(
        @NotNull Long storeId,
        List<RestockOrderLineRequest> lines,
        Instant expectedDeliveryAt,
        String notes
) {
    public record RestockOrderLineRequest(
            @NotNull Long storeProductId,
            @NotNull @Positive Integer quantity
    ) {}
}
