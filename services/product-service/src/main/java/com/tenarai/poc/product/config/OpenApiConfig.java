package com.tenarai.poc.product.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Contact;
import io.swagger.v3.oas.annotations.info.Info;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(
        info = @Info(
                title = "Product Management API",
                version = "1.0.0",
                description = """
                        REST APIs for managing products.
                        Supports product creation, retrieval,
                        updating, deletion, pagination and search.
                        """,
                contact = @Contact(
                        name = "Product Management Team"
                )
        )
)
public class OpenApiConfig {
}