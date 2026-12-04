package com.tenarai.poc.order.config;

import feign.RequestInterceptor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class FeignConfig {

    @Bean
    public RequestInterceptor internalApiKeyInterceptor(
            @Value("${internal.security.api-key}") String apiKey
    ) {
        return requestTemplate ->
                requestTemplate.header("X-Internal-API-Key", apiKey);
    }
}