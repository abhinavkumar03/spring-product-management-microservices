package com.tenarai.poc.order.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Contact;
import io.swagger.v3.oas.annotations.info.Info;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(
        info = @Info(
                title = "Order Management API",
                version = "1.0.0",
                description = "APIs for creating, retrieving and managing customer orders.",
                contact = @Contact(
                        name = "Tenarai POC"
                )
        )
)
public class OpenApiConfig {
}