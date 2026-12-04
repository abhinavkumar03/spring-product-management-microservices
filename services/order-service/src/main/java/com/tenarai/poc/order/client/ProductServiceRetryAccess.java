package com.tenarai.poc.order.client;

import com.tenarai.poc.order.dto.response.ProductResponse;
import io.github.resilience4j.retry.annotation.Retry;
import org.springframework.stereotype.Component;

@Component
public class ProductServiceRetryAccess {

    private final ProductServiceClient productServiceClient;

    public ProductServiceRetryAccess(
            ProductServiceClient productServiceClient
    ) {
        this.productServiceClient = productServiceClient;
    }

    @Retry(name = "productServiceRead")
    public ProductResponse getProductById(Long productId) {
        return productServiceClient.getProductById(productId);
    }
}