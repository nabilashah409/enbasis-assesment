package com.example.app.dto;

import com.example.app.entity.PriceHistory;

import java.math.BigDecimal;
import java.time.Instant;

public record PriceHistoryResponse(
        Long id,
        Long productId,
        BigDecimal ourPrice,
        BigDecimal marketPrice,
        Instant recordedAt
) {
    public static PriceHistoryResponse from(PriceHistory ph) {
        return new PriceHistoryResponse(
                ph.getId(),
                ph.getStoreProduct().getId(),
                ph.getOurPrice(),
                ph.getMarketPrice(),
                ph.getRecordedAt()
        );
    }
}
