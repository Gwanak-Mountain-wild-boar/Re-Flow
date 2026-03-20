package com.a103.backend.common.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class SwaggerConfig {

    @Value("${swagger.server-url:}")
    private String swaggerServerUrl;

    @Bean
    public OpenAPI openAPI() {
        OpenAPI openAPI = new OpenAPI()
                .components(new Components())
                .info(apiInfo());

        if (!swaggerServerUrl.isBlank()) {
            openAPI.servers(List.of(new Server().url(swaggerServerUrl)));
        }

        return openAPI;
    }

    private Info apiInfo() {
        return new Info()
                .title("Donation Service API Document")
                .description("기부 플랫폼 백엔드 서비스를 위한 Swagger API 문서입니다.")
                .version("1.0.0");
    }
}
