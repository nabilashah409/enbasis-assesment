package com.example.app.dto;

import jakarta.validation.constraints.NotNull;

public record UpdateRestockOrderStatusRequest(
        @NotNull String status
) {}
