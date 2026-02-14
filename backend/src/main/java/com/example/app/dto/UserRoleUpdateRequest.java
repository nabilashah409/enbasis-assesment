package com.example.app.dto;

import com.example.app.entity.Role;

import jakarta.validation.constraints.NotNull;

public record UserRoleUpdateRequest(@NotNull Role role) {}
