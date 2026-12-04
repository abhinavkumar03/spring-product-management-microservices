package com.tenarai.poc.product.controller;

import com.tenarai.poc.product.dto.request.StockReservationRequest;
import com.tenarai.poc.product.dto.response.ProductResponse;
import com.tenarai.poc.product.service.ProductService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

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
    public ResponseEntity<Void> reserveStock(
            @PathVariable Long id,
            @Valid @RequestBody StockReservationRequest request
    ) {
        boolean reserved = productService.reserveStock(
                id,
                request.quantity()
        );

        if (!reserved) {
            return ResponseEntity.status(HttpStatus.CONFLICT).build();
        }

        return ResponseEntity.noContent().build();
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