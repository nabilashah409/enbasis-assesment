package com.example.app.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record RestockReportItem(
        Long storeId,
        String storeName,
        Long productId,
        String productName,
        BigDecimal ourPrice,
        Integer stock,
        Integer restockAt,
        boolean restockSoon,
        BigDecimal marketPrice,
        String priceFlag,
        Integer suggestedOrderQty,
        Integer leadTimeDays,
        Instant estimatedArrivalAt,
        Integer estimatedDaysUntilOutOfStock
) {}
