package com.example.app.service;

import com.example.app.dto.CategoryRequest;
import com.example.app.dto.CategoryResponse;
import com.example.app.entity.Category;
import com.example.app.entity.Store;
import com.example.app.entity.User;
import com.example.app.repository.CategoryRepository;
import com.example.app.repository.StoreRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final StoreRepository storeRepository;
    private final CurrentUserService currentUserService;
    private final PermissionService permissionService;
    private final StoreAccessService storeAccessService;

    public CategoryService(CategoryRepository categoryRepository, StoreRepository storeRepository,
                           CurrentUserService currentUserService, PermissionService permissionService,
                           StoreAccessService storeAccessService) {
        this.categoryRepository = categoryRepository;
        this.storeRepository = storeRepository;
        this.currentUserService = currentUserService;
        this.permissionService = permissionService;
        this.storeAccessService = storeAccessService;
    }

    @Transactional(readOnly = true)
    public List<CategoryResponse> findByStoreId(Long storeId) {
        storeAccessService.requireAccessToStore(currentUserService.getCurrentUser(), storeId);
        return categoryRepository.findByStoreIdOrderByNameAsc(storeId).stream()
                .map(CategoryResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public CategoryResponse findById(Long id) {
        Category cat = categoryRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Category not found"));
        storeAccessService.requireAccessToStore(currentUserService.getCurrentUser(), cat.getStore().getId());
        return CategoryResponse.from(cat);
    }

    @Transactional
    public CategoryResponse create(CategoryRequest request) {
        User user = currentUserService.getCurrentUser();
        permissionService.requireCanManageCategories(user);
        storeAccessService.requireAccessToStore(user, request.storeId());
        Store store = storeRepository.findById(request.storeId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Store not found"));
        Category category = new Category();
        category.setStore(store);
        category.setName(request.name().trim());
        category = categoryRepository.save(category);
        return CategoryResponse.from(category);
    }

    @Transactional
    public CategoryResponse update(Long id, CategoryRequest request) {
        User user = currentUserService.getCurrentUser();
        permissionService.requireCanManageCategories(user);
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Category not found"));
        storeAccessService.requireAccessToStore(user, category.getStore().getId());
        category.setName(request.name().trim());
        return CategoryResponse.from(categoryRepository.save(category));
    }

    @Transactional
    public void delete(Long id) {
        User user = currentUserService.getCurrentUser();
        permissionService.requireCanManageCategories(user);
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Category not found"));
        storeAccessService.requireAccessToStore(user, category.getStore().getId());
        categoryRepository.deleteById(id);
    }
}
