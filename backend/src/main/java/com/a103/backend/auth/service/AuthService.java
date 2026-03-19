package com.a103.backend.auth.service;

import com.a103.backend.auth.dto.request.LoginRequest;
import com.a103.backend.auth.dto.response.LoginResponse;
import com.a103.backend.common.security.JwtTokenProvider;
import com.a103.backend.user.entity.User;
import com.a103.backend.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AuthService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;

    public LoginResponse login(LoginRequest request) {
        User user = userRepository.findByEmail(request.email())
                .orElseThrow(AuthException::userNotFound);

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw AuthException.invalidPassword();
        }

        String accessToken = jwtTokenProvider.generateAccessToken(user);
        return new LoginResponse(accessToken);
    }
}
