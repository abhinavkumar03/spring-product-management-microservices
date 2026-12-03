package com.tenarai.poc.order.controller;

import com.tenarai.poc.order.dto.request.CreateOrderRequest;
import com.tenarai.poc.order.dto.response.OrderResponse;
import com.tenarai.poc.order.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping
    public ResponseEntity<OrderResponse> createOrder(
            @Valid @RequestBody CreateOrderRequest request,
            Authentication authentication
    ) {
        String customerEmail = authentication.getName();

        OrderResponse response = orderService.createOrder(
                request,
                customerEmail
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }
}