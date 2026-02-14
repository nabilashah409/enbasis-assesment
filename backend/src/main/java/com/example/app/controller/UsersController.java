package com.example.app.controller;

import com.example.app.dto.ChangePasswordRequest;
import com.example.app.dto.UpdateProfileRequest;
import com.example.app.dto.UserResponse;
import com.example.app.dto.UserRoleUpdateRequest;
import com.example.app.dto.UserStoreAccessRequest;
import com.example.app.service.UserService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/users")
public class UsersController {

    private final UserService userService;

    public UsersController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/me")
    public UserResponse getCurrentUser() {
        return userService.getCurrentUserProfile();
    }

    @PatchMapping("/me")
    public UserResponse updateCurrentUserProfile(@Valid @RequestBody UpdateProfileRequest request) {
        return userService.updateCurrentUserEmail(request.email());
    }

    @PostMapping("/me/change-password")
    public void changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        userService.changePassword(request);
    }

    @GetMapping
    public List<UserResponse> list() {
        return userService.list();
    }

    @PatchMapping("/{id}/role")
    public UserResponse updateRole(@PathVariable Long id, @Valid @RequestBody UserRoleUpdateRequest request) {
        return userService.updateRole(id, request);
    }

    @GetMapping("/{id}/stores")
    public List<Long> getStoreAccess(@PathVariable Long id) {
        return userService.getStoreIds(id);
    }

    @PutMapping("/{id}/stores")
    public List<Long> setStoreAccess(@PathVariable Long id, @Valid @RequestBody UserStoreAccessRequest request) {
        return userService.setStoreAccess(id, request.storeIds());
    }
}
