package com.example.app.service;

import com.example.app.entity.Role;
import com.example.app.entity.Store;
import com.example.app.entity.User;
import com.example.app.repository.StoreRepository;
import com.example.app.repository.UserStoreAccessRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class StoreAccessService {

    private final UserStoreAccessRepository userStoreAccessRepository;
    private final StoreRepository storeRepository;

    public StoreAccessService(UserStoreAccessRepository userStoreAccessRepository,
                              StoreRepository storeRepository) {
        this.userStoreAccessRepository = userStoreAccessRepository;
        this.storeRepository = storeRepository;
    }

    /**
     * Returns store IDs the user is allowed to access. OWNER sees all stores; others see only granted stores.
     */
    @Transactional(readOnly = true)
    public List<Long> getAccessibleStoreIds(User user) {
        if (user.getRole() == Role.OWNER) {
            return storeRepository.findAllByOrderByNameAsc().stream().map(Store::getId).toList();
        }
        return userStoreAccessRepository.findStoreIdsByUserId(user.getId());
    }

    /**
     * Throws if the user does not have access to the given store.
     */
    @Transactional(readOnly = true)
    public void requireAccessToStore(User user, Long storeId) {
        if (user.getRole() == Role.OWNER) {
            if (!storeRepository.existsById(storeId)) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Store not found");
            }
            return;
        }
        if (!userStoreAccessRepository.existsByUser_IdAndStore_Id(user.getId(), storeId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No access to this store");
        }
    }
}
