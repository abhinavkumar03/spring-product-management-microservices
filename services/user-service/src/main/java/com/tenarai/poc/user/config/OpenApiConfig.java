package com.tenarai.poc.user.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI userServiceOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("User Management API")
                        .description(
                                "APIs for user registration, authentication, "
                                        + "authorization and profile management"
                        )
                        .version("1.0.0"));
    }
}