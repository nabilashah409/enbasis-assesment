package com.example.app.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.List;

public record BulkPriceRequest(
        @NotEmpty List<Long> productIds,
        @NotNull @DecimalMin("0") BigDecimal price
) {}
