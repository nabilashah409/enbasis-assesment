package com.example.app.dto;

import jakarta.validation.constraints.NotNull;

import java.util.List;

public record UserStoreAccessRequest(@NotNull List<Long> storeIds) {}
