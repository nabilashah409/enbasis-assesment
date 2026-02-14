package com.example.app.service;

import com.example.app.dto.ChangePasswordRequest;
import com.example.app.dto.UserResponse;
import com.example.app.dto.UserRoleUpdateRequest;
import com.example.app.entity.Role;
import com.example.app.entity.Store;
import com.example.app.entity.User;
import com.example.app.entity.UserStoreAccess;
import com.example.app.repository.StoreRepository;
import com.example.app.repository.UserRepository;
import com.example.app.repository.UserStoreAccessRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final StoreRepository storeRepository;
    private final UserStoreAccessRepository userStoreAccessRepository;
    private final CurrentUserService currentUserService;
    private final PermissionService permissionService;
    private final StoreAccessService storeAccessService;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, StoreRepository storeRepository,
                       UserStoreAccessRepository userStoreAccessRepository,
                       CurrentUserService currentUserService,
                       PermissionService permissionService,
                       StoreAccessService storeAccessService,
                       PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.storeRepository = storeRepository;
        this.userStoreAccessRepository = userStoreAccessRepository;
        this.currentUserService = currentUserService;
        this.permissionService = permissionService;
        this.storeAccessService = storeAccessService;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public UserResponse getCurrentUserProfile() {
        User user = currentUserService.getCurrentUser();
        return UserResponse.from(user);
    }

    @Transactional
    public UserResponse updateCurrentUserEmail(String email) {
        User user = currentUserService.getCurrentUser();
        user.setEmail(email != null && !email.isBlank() ? email.trim() : null);
        return UserResponse.from(userRepository.save(user));
    }

    @Transactional
    public void changePassword(ChangePasswordRequest request) {
        User user = currentUserService.getCurrentUser();
        if (!passwordEncoder.matches(request.currentPassword(), user.getPassword())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Current password is incorrect");
        }
        user.setPassword(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);
    }

    @Transactional(readOnly = true)
    public List<UserResponse> list() {
        permissionService.requireCanManageUsers(currentUserService.getCurrentUser());
        return userRepository.findAll().stream()
                .map(UserResponse::from)
                .toList();
    }

    @Transactional
    public UserResponse updateRole(Long id, UserRoleUpdateRequest request) {
        User current = currentUserService.getCurrentUser();
        permissionService.requireCanManageUsers(current);
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
        if (user.getId().equals(current.getId()) && request.role() != Role.OWNER) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot demote yourself from Owner");
        }
        user.setRole(request.role());
        return UserResponse.from(userRepository.save(user));
    }

    @Transactional(readOnly = true)
    public List<Long> getStoreIds(Long userId) {
        permissionService.requireCanManageUsers(currentUserService.getCurrentUser());
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
        if (user.getRole() == Role.OWNER) {
            return storeRepository.findAllByOrderByNameAsc().stream().map(Store::getId).toList();
        }
        return userStoreAccessRepository.findStoreIdsByUserId(userId);
    }

    @Transactional
    public List<Long> setStoreAccess(Long userId, List<Long> storeIds) {
        permissionService.requireCanManageUsers(currentUserService.getCurrentUser());
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
        if (user.getRole() == Role.OWNER) {
            return storeAccessService.getAccessibleStoreIds(user);
        }
        userStoreAccessRepository.deleteByUserId(userId);
        for (Long storeId : storeIds) {
            Store store = storeRepository.findById(storeId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Store not found: " + storeId));
            UserStoreAccess ua = new UserStoreAccess();
            ua.setUser(user);
            ua.setStore(store);
            userStoreAccessRepository.save(ua);
        }
        return userStoreAccessRepository.findStoreIdsByUserId(userId);
    }
}
