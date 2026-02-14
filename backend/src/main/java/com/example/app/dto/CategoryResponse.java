package com.example.app.dto;

import com.example.app.entity.Category;

import java.time.Instant;

public record CategoryResponse(Long id, Long storeId, String name, Instant createdAt) {

    public static CategoryResponse from(Category c) {
        return new CategoryResponse(c.getId(), c.getStore().getId(), c.getName(), c.getCreatedAt());
    }
}
