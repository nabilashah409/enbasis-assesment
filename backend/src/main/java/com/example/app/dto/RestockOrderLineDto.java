package com.example.app.dto;

public record RestockOrderLineDto(
        Long id,
        Long storeProductId,
        String productName,
        Integer quantity,
        Integer receivedQuantity
) {}
