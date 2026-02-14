package com.example.app.dto;

import com.example.app.entity.Role;

public record LoginResponse(String token, String username, Role role) {}
