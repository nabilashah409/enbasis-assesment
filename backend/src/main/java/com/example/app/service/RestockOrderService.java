package com.example.app.service;

import com.example.app.dto.PlaceRestockOrderRequest;
import com.example.app.dto.RestockOrderResponse;
import com.example.app.dto.UpdateRestockOrderStatusRequest;
import com.example.app.entity.*;
import com.example.app.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Service
public class RestockOrderService {

    private final RestockOrderRepository restockOrderRepository;
    private final RestockOrderLineRepository restockOrderLineRepository;
    private final StoreRepository storeRepository;
    private final StoreProductRepository storeProductRepository;
    private final CurrentUserService currentUserService;
    private final StoreAccessService storeAccessService;
    private final PermissionService permissionService;

    public RestockOrderService(RestockOrderRepository restockOrderRepository,
                               RestockOrderLineRepository restockOrderLineRepository,
                               StoreRepository storeRepository,
                               StoreProductRepository storeProductRepository,
                               CurrentUserService currentUserService,
                               StoreAccessService storeAccessService,
                               PermissionService permissionService) {
        this.restockOrderRepository = restockOrderRepository;
        this.restockOrderLineRepository = restockOrderLineRepository;
        this.storeRepository = storeRepository;
        this.storeProductRepository = storeProductRepository;
        this.currentUserService = currentUserService;
        this.storeAccessService = storeAccessService;
        this.permissionService = permissionService;
    }

    @Transactional
    public RestockOrderResponse placeOrder(PlaceRestockOrderRequest request) {
        User user = currentUserService.getCurrentUser();
        permissionService.requireCanManageStock(user);
        storeAccessService.requireAccessToStore(user, request.storeId());

        Store store = storeRepository.findById(request.storeId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Store not found"));

        if (request.lines() == null || request.lines().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "At least one line item is required");
        }

        RestockOrder order = new RestockOrder();
        order.setStore(store);
        order.setStatus(RestockOrder.RestockOrderStatus.PENDING);
        order.setExpectedDeliveryAt(request.expectedDeliveryAt());
        order.setNotes(request.notes());
        order.setCreatedBy(user);

        List<RestockOrderLine> lines = new ArrayList<>();
        for (PlaceRestockOrderRequest.RestockOrderLineRequest lineReq : request.lines()) {
            StoreProduct sp = storeProductRepository.findById(lineReq.storeProductId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                            "Store product not found: " + lineReq.storeProductId()));
            if (!sp.getStore().getId().equals(store.getId())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Product not in this store");
            }
            RestockOrderLine line = new RestockOrderLine();
            line.setRestockOrder(order);
            line.setStoreProduct(sp);
            line.setQuantity(lineReq.quantity());
            lines.add(line);
        }
        order.setLines(lines);
        restockOrderRepository.save(order);
        for (RestockOrderLine line : lines) {
            restockOrderLineRepository.save(line);
        }
        return RestockOrderResponse.from(order);
    }

    /** List orders: by store if storeId set, otherwise all accessible stores. */
    @Transactional(readOnly = true)
    public List<RestockOrderResponse> listAllAccessible(Long storeId) {
        User user = currentUserService.getCurrentUser();
        permissionService.requireCanManageStock(user);
        List<Long> allowedIds = storeAccessService.getAccessibleStoreIds(user);
        if (allowedIds.isEmpty()) return List.of();
        if (storeId != null) {
            if (!allowedIds.contains(storeId)) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No access to store");
            return restockOrderRepository.findByStoreIdOrderByCreatedAtDesc(storeId).stream()
                    .map(RestockOrderResponse::from)
                    .toList();
        }
        List<RestockOrderResponse> result = new ArrayList<>();
        for (Long sid : allowedIds) {
            result.addAll(restockOrderRepository.findByStoreIdOrderByCreatedAtDesc(sid).stream()
                    .map(RestockOrderResponse::from)
                    .toList());
        }
        result.sort((a, b) -> (b.createdAt().compareTo(a.createdAt())));
        return result;
    }

    @Transactional(readOnly = true)
    public RestockOrderResponse getById(Long id) {
        User user = currentUserService.getCurrentUser();
        permissionService.requireCanManageStock(user);
        RestockOrder order = restockOrderRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Restock order not found"));
        storeAccessService.requireAccessToStore(user, order.getStore().getId());
        return RestockOrderResponse.from(order);
    }

    @Transactional
    public RestockOrderResponse updateStatus(Long id, UpdateRestockOrderStatusRequest request) {
        User user = currentUserService.getCurrentUser();
        permissionService.requireCanManageStock(user);
        RestockOrder order = restockOrderRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Restock order not found"));
        storeAccessService.requireAccessToStore(user, order.getStore().getId());

        RestockOrder.RestockOrderStatus newStatus;
        try {
            newStatus = RestockOrder.RestockOrderStatus.valueOf(request.status().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid status: " + request.status());
        }
        order.setStatus(newStatus);
        if (newStatus == RestockOrder.RestockOrderStatus.DELIVERED) {
            order.setDeliveredAt(Instant.now());
            List<RestockOrderLine> lines = restockOrderLineRepository.findByRestockOrderIdOrderById(order.getId());
            for (RestockOrderLine line : lines) {
                StoreProduct sp = line.getStoreProduct();
                sp.setStock(sp.getStock() + line.getQuantity());
                storeProductRepository.save(sp);
                line.setReceivedQuantity(line.getQuantity());
                restockOrderLineRepository.save(line);
            }
        }
        restockOrderRepository.save(order);
        return RestockOrderResponse.from(order);
    }
}
