package com.tenarai.poc.order.client;

import com.tenarai.poc.order.dto.request.StockReservationRequest;
import com.tenarai.poc.order.dto.response.ProductResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "product-service", path = "/internal/products")
public interface ProductServiceClient {

    @GetMapping("/{id}")
    ProductResponse getProductById(@PathVariable("id") Long id);

    @PostMapping("/{id}/reserve")
    void reserveStock(
            @PathVariable("id") Long id,
            @RequestBody StockReservationRequest request
    );

    @PostMapping("/{id}/release")
    void releaseStock(
            @PathVariable("id") Long id,
            @RequestBody StockReservationRequest request
    );
}