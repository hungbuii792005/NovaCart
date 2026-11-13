package com.ecommerce.common.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Schema;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {
    @Bean
    public OpenAPI ecommerceOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Ecommerce Fullstack API")
                        .version("v1")
                        .description("REST API nền tảng cho website thương mại điện tử."))
                .components(new Components()
                        .addSchemas("ApiResponse", new Schema<>().description("Chuẩn response gồm success, code, message, data và timestamp")));
    }
}
