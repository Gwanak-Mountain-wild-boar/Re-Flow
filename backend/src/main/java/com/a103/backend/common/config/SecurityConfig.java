package com.a103.backend.common.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            // REST API이므로 CSRF 비활성화
            .csrf(csrf -> csrf.disable())
            .authorizeHttpRequests(auth -> auth
                // Swagger UI 및 API Docs 경로 접근 허용
                .requestMatchers(
                        "/swagger-ui/**", 
                        "/swagger-ui.html", 
                        "/v3/api-docs/**", 
                        "/swagger-resources/**", 
                        "/webjars/**"
                ).permitAll()
                // 블록체인 내부 API 접근 허용 (msa 내부 호출 용도)
                .requestMatchers("/api/v1/internal/**").permitAll()
                // 나머지는 임시로 모두 허용 (본격적인 JWT 설정 시 인증 필요로 변경)
                .anyRequest().permitAll() 
            );

        return http.build();
    }
}
