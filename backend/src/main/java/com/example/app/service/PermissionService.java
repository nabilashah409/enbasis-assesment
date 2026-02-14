package com.example.app.service;

import com.example.app.entity.Role;
import com.example.app.entity.User;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class PermissionService {

    public void requireOwnerOrManager(User user) {
        if (user.getRole() == Role.VIEWER) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Viewer cannot perform this action");
        }
    }

    public void requireOwner(User user) {
        if (user.getRole() != Role.OWNER) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only Owner can perform this action");
        }
    }

    public void requireCanManageStores(User user) {
        if (user.getRole() != Role.OWNER) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only Owner can manage stores");
        }
    }

    public void requireCanManageCategories(User user) {
        if (user.getRole() != Role.OWNER) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only Owner can manage categories");
        }
    }

    public void requireCanManageUsers(User user) {
        if (user.getRole() != Role.OWNER) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only Owner can manage users");
        }
    }

    public void requireCanManageProducts(User user) {
        if (user.getRole() == Role.VIEWER) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Viewer cannot manage products");
        }
    }

    public void requireCanManageStock(User user) {
        if (user.getRole() == Role.VIEWER) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Viewer cannot manage stock");
        }
    }
}
