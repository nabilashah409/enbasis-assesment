package com.example.app.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record ProductRequest(
        @NotNull Long storeId,
        @NotNull Long categoryId,
        Long productCatalogId,  // when set, add existing catalog product to this store
        @Size(max = 255) String name,
        @Size(max = 2000) String description,
        @NotNull @DecimalMin("0") BigDecimal price,
        @NotNull Integer stock,
        @Size(max = 255) String seller,
        Integer restockAt,
        @Size(max = 255) String supplier,
        @jakarta.validation.constraints.DecimalMin("0") BigDecimal costPrice,
        @jakarta.validation.constraints.Min(0) Integer leadTimeDays
) {

    public Integer restockAt() {
        return restockAt != null ? restockAt : 10;
    }
}
