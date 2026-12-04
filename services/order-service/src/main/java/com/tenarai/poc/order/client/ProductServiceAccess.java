package com.tenarai.poc.order.client;

import com.tenarai.poc.order.dto.response.ProductResponse;
import com.tenarai.poc.order.exception.ProductServiceException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.springframework.stereotype.Component;
import io.github.resilience4j.retry.annotation.Retry;
import com.tenarai.poc.order.exception.ProductUnavailableException;
import feign.FeignException;

@Component
public class ProductServiceAccess {

    private final ProductServiceClient productServiceClient;

    public ProductServiceAccess(ProductServiceClient productServiceClient) {
        this.productServiceClient = productServiceClient;
    }

    @Retry(
            name = "productServiceRead",
            fallbackMethod = "getProductFallback"
    )
    @CircuitBreaker(
            name = "productService",
            fallbackMethod = "getProductFallback"
    )
    public ProductResponse getProductById(Long productId) {
        return productServiceClient.getProductById(productId);
    }

    public ProductResponse getProductFallback(
            Long productId,
            Throwable exception
    ) {
        if (exception instanceof FeignException.NotFound) {
            throw new ProductUnavailableException(
                    "Product not found: " + productId
            );
        }

        throw new ProductServiceException(
                "Product Service is temporarily unavailable. Please try again later.",
                exception
        );
    }
}