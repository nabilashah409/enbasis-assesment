package com.example.app.controller;

import com.example.app.dto.PlaceRestockOrderRequest;
import com.example.app.dto.RestockOrderResponse;
import com.example.app.dto.UpdateRestockOrderStatusRequest;
import com.example.app.service.RestockOrderService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/restock-orders")
public class RestockOrderController {

    private final RestockOrderService restockOrderService;

    public RestockOrderController(RestockOrderService restockOrderService) {
        this.restockOrderService = restockOrderService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RestockOrderResponse placeOrder(@Valid @RequestBody PlaceRestockOrderRequest request) {
        return restockOrderService.placeOrder(request);
    }

    @GetMapping
    public List<RestockOrderResponse> list(@RequestParam(required = false) Long storeId) {
        return restockOrderService.listAllAccessible(storeId);
    }

    @GetMapping("/{id}")
    public RestockOrderResponse get(@PathVariable Long id) {
        return restockOrderService.getById(id);
    }

    @PatchMapping("/{id}/status")
    public RestockOrderResponse updateStatus(@PathVariable Long id,
                                             @Valid @RequestBody UpdateRestockOrderStatusRequest request) {
        return restockOrderService.updateStatus(id, request);
    }
}
