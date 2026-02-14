package com.example.app.dto;

import com.example.app.entity.Store;

import java.time.Instant;

public record StoreResponse(Long id, String name, String slug, Instant createdAt) {

    public static StoreResponse from(Store s) {
        return new StoreResponse(s.getId(), s.getName(), s.getSlug(), s.getCreatedAt());
    }
}
