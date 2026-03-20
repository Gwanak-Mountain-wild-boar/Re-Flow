package com.a103.backend.common.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class SwaggerConfig {

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI()
                .components(new Components())
                .servers(List.of(new Server().url("/api")))
                .info(apiInfo());
    }

    private Info apiInfo() {
        return new Info()
                .title("Donation Service API Document")
                .description("기부 플랫폼 백엔드 서비스를 위한 Swagger API 문서입니다.")
                .version("1.0.0");
    }
}
