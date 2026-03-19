package com.a103.backend.auth.controller;

import com.a103.backend.auth.dto.request.DonorSignupRequest;
import com.a103.backend.auth.dto.request.LoginRequest;
import com.a103.backend.auth.dto.response.LoginResponse;
import com.a103.backend.auth.service.AuthService;
import com.a103.backend.common.dto.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<LoginResponse>> login(@Valid @RequestBody LoginRequest request) {
        LoginResponse response = authService.login(request);
        return ResponseEntity.ok(ApiResponse.ok("로그인을 완료하였습니다.", response));
    }

    @PostMapping("/donor")
    public ResponseEntity<ApiResponse<LoginResponse>> signupDonor(@Valid @RequestBody DonorSignupRequest request) {
        LoginResponse response = authService.signupDonor(request);
        return ResponseEntity.ok(ApiResponse.ok("회원가입에 성공했습니다.", response));
    }
}
