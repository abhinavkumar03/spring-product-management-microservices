package com.tenarai.poc.order.client;

import com.tenarai.poc.order.dto.response.ProductResponse;
import com.tenarai.poc.order.exception.ProductServiceException;
import com.tenarai.poc.order.exception.ProductUnavailableException;
import feign.FeignException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.springframework.stereotype.Component;

@Component
public class ProductServiceAccess {

    private final ProductServiceRetryAccess retryAccess;

    public ProductServiceAccess(
            ProductServiceRetryAccess retryAccess
    ) {
        this.retryAccess = retryAccess;
    }

    @CircuitBreaker(
            name = "productService",
            fallbackMethod = "getProductFallback"
    )
    public ProductResponse getProductById(Long productId) {
        return retryAccess.getProductById(productId);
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