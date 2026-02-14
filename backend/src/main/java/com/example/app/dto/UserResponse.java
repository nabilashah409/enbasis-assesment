package com.example.app.dto;

import com.example.app.entity.Role;
import com.example.app.entity.User;

public record UserResponse(Long id, String username, String email, Role role) {
    public static UserResponse from(User u) {
        return new UserResponse(u.getId(), u.getUsername(), u.getEmail(), u.getRole());
    }
}
