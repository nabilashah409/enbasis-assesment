package com.example.app.service;

import com.example.app.dto.StoreRequest;
import com.example.app.dto.StoreResponse;
import com.example.app.entity.Store;
import com.example.app.entity.User;
import com.example.app.repository.StoreRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class StoreService {

    private final StoreRepository storeRepository;
    private final CurrentUserService currentUserService;
    private final PermissionService permissionService;
    private final StoreAccessService storeAccessService;

    public StoreService(StoreRepository storeRepository, CurrentUserService currentUserService,
                        PermissionService permissionService, StoreAccessService storeAccessService) {
        this.storeRepository = storeRepository;
        this.currentUserService = currentUserService;
        this.permissionService = permissionService;
        this.storeAccessService = storeAccessService;
    }

    @Transactional(readOnly = true)
    public List<StoreResponse> findAll() {
        User user = currentUserService.getCurrentUser();
        List<Long> allowedIds = storeAccessService.getAccessibleStoreIds(user);
        return storeRepository.findAllByOrderByNameAsc().stream()
                .filter(s -> allowedIds.contains(s.getId()))
                .map(StoreResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public StoreResponse findById(Long id) {
        User user = currentUserService.getCurrentUser();
        storeAccessService.requireAccessToStore(user, id);
        Store store = storeRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Store not found"));
        return StoreResponse.from(store);
    }

    @Transactional
    public StoreResponse create(StoreRequest request) {
        User user = currentUserService.getCurrentUser();
        permissionService.requireCanManageStores(user);
        if (storeRepository.findBySlug(request.slug()).isPresent()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Slug already exists");
        }
        Store store = new Store();
        store.setName(request.name().trim());
        store.setSlug(request.slug().trim().toLowerCase().replaceAll("\\s+", "-"));
        store = storeRepository.save(store);
        return StoreResponse.from(store);
    }

    @Transactional
    public StoreResponse update(Long id, StoreRequest request) {
        permissionService.requireCanManageStores(currentUserService.getCurrentUser());
        Store store = storeRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Store not found"));
        store.setName(request.name().trim());
        String slug = request.slug().trim().toLowerCase().replaceAll("\\s+", "-");
        storeRepository.findBySlug(slug).filter(s -> !s.getId().equals(id)).ifPresent(s -> {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Slug already exists");
        });
        store.setSlug(slug);
        return StoreResponse.from(storeRepository.save(store));
    }

    @Transactional
    public void delete(Long id) {
        permissionService.requireCanManageStores(currentUserService.getCurrentUser());
        if (!storeRepository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Store not found");
        }
        storeRepository.deleteById(id);
    }
}
