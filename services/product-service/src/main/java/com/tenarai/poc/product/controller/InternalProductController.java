package com.tenarai.poc.product.controller;

import com.tenarai.poc.product.dto.request.StockReservationRequest;
import com.tenarai.poc.product.dto.response.ProductResponse;
import com.tenarai.poc.product.exception.ProductNotFoundException;
import com.tenarai.poc.product.exception.StockReservationException;
import com.tenarai.poc.product.service.ProductService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.Map;

@RestController
@RequestMapping("/internal/products")
public class InternalProductController {

    private final ProductService productService;

    public InternalProductController(ProductService productService) {
        this.productService = productService;
    }

    @GetMapping("/{id}")
    public ProductResponse getProductById(@PathVariable Long id) {
        return productService.getProductById(id);
    }

    @PostMapping("/{id}/reserve")
    public ResponseEntity<?> reserveStock(
            @PathVariable Long id,
            @Valid @RequestBody StockReservationRequest request
    ) {
        try {
            productService.reserveStock(id, request.quantity());
            return ResponseEntity.noContent().build();
        } catch (ProductNotFoundException ex) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of(
                    "timestamp", Instant.now().toString(),
                    "status", 404,
                    "error", "Not Found",
                    "code", "PRODUCT_NOT_FOUND",
                    "message", ex.getMessage()
            ));
        } catch (StockReservationException ex) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of(
                    "timestamp", Instant.now().toString(),
                    "status", 409,
                    "error", "Conflict",
                    "code", ex.getCode(),
                    "message", ex.getMessage(),
                    "availableStock", ex.getAvailableStock(),
                    "requestedQuantity", ex.getRequestedQuantity()
            ));
        }
    }

    @PostMapping("/{id}/release")
    public ResponseEntity<Void> releaseStock(
            @PathVariable Long id,
            @Valid @RequestBody StockReservationRequest request
    ) {
        boolean released = productService.releaseStock(
                id,
                request.quantity()
        );

        if (!released) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.noContent().build();
    }
}