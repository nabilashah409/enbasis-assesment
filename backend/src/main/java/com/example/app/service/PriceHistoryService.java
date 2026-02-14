package com.example.app.service;

import com.example.app.dto.PriceHistoryResponse;
import com.example.app.repository.PriceHistoryRepository;
import com.example.app.repository.StoreProductRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class PriceHistoryService {

    private final PriceHistoryRepository priceHistoryRepository;
    private final StoreProductRepository storeProductRepository;
    private final CurrentUserService currentUserService;
    private final StoreAccessService storeAccessService;

    public PriceHistoryService(PriceHistoryRepository priceHistoryRepository,
                                StoreProductRepository storeProductRepository,
                                CurrentUserService currentUserService,
                                StoreAccessService storeAccessService) {
        this.priceHistoryRepository = priceHistoryRepository;
        this.storeProductRepository = storeProductRepository;
        this.currentUserService = currentUserService;
        this.storeAccessService = storeAccessService;
    }

    @Transactional(readOnly = true)
    public List<PriceHistoryResponse> getHistory(Long storeProductId, int limit) {
        var user = currentUserService.getCurrentUser();
        var sp = storeProductRepository.findById(storeProductId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found"));
        storeAccessService.requireAccessToStore(user, sp.getStore().getId());
        return priceHistoryRepository.findByStoreProductIdOrderByRecordedAtDesc(storeProductId, PageRequest.of(0, Math.min(limit, 100)))
                .stream()
                .map(PriceHistoryResponse::from)
                .toList();
    }
}
