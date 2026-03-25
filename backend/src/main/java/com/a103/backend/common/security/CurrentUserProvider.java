package com.a103.backend.common.security;

import com.a103.backend.common.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CurrentUserProvider {

    private final JwtTokenProvider jwtTokenProvider;

    public Integer getCurrentUserId(String authorizationHeader) {
        String token = extractBearerToken(authorizationHeader);
        validateToken(token);
        return jwtTokenProvider.getUserId(token);
    }

    public String getCurrentToken(String authorizationHeader) {
        String token = extractBearerToken(authorizationHeader);
        validateToken(token);
        return token;
    }

    private String extractBearerToken(String authorizationHeader) {
        if (authorizationHeader == null || !authorizationHeader.startsWith("Bearer ")) {
            throw new BusinessException(
                    "INVALID_AUTHORIZATION_HEADER",
                    "유효하지 않은 Authorization 헤더입니다.",
                    HttpStatus.UNAUTHORIZED
            );
        }

        String token = authorizationHeader.substring(7).trim();
        if (token.isEmpty()) {
            throw new BusinessException(
                    "INVALID_AUTHORIZATION_HEADER",
                    "유효하지 않은 Authorization 헤더입니다.",
                    HttpStatus.UNAUTHORIZED
            );
        }

        return token;
    }

    private void validateToken(String token) {
        if (!jwtTokenProvider.validateToken(token)) {
            throw new BusinessException(
                    "INVALID_ACCESS_TOKEN",
                    "유효하지 않은 Access Token입니다.",
                    HttpStatus.UNAUTHORIZED
            );
        }
    }
}