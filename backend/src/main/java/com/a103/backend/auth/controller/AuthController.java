package com.a103.backend.auth.controller;

import com.a103.backend.auth.dto.request.BeneficiarySignupRequest;
import com.a103.backend.auth.dto.request.DonorSignupRequest;
import com.a103.backend.auth.dto.request.LoginRequest;
import com.a103.backend.auth.dto.request.StoreSignupRequest;
import com.a103.backend.auth.dto.response.LoginResponse;
import com.a103.backend.auth.service.AuthService;
import com.a103.backend.common.dto.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.parameters.RequestBody;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<LoginResponse>> login(@Valid @org.springframework.web.bind.annotation.RequestBody LoginRequest request) {
        LoginResponse response = authService.login(request);
        return ResponseEntity.ok(ApiResponse.ok("로그인을 완료하였습니다.", response));
    }

    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<Void>> logout(@RequestHeader(name = "Authorization", required = false) String authorizationHeader) {
        authService.logout(authorizationHeader);
        return ResponseEntity.ok(ApiResponse.ok("로그아웃이 완료되었습니다.", null));
    }

    @PostMapping("/donor")
    public ResponseEntity<ApiResponse<LoginResponse>> signupDonor(@Valid @org.springframework.web.bind.annotation.RequestBody DonorSignupRequest request) {
        LoginResponse response = authService.signupDonor(request);
        return ResponseEntity.ok(ApiResponse.ok("회원가입에 성공했습니다.", response));
    }

    @Operation(summary = "수혜자 회원가입")
    @RequestBody(
            required = true,
            content = @Content(
                    mediaType = MediaType.MULTIPART_FORM_DATA_VALUE,
                    schema = @Schema(implementation = BeneficiarySignupRequest.class)
            )
    )
    @PostMapping(value = "/beneficiary", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<LoginResponse>> signupBeneficiary(@Valid @ModelAttribute BeneficiarySignupRequest request) {
        LoginResponse response = authService.signupBeneficiary(request);
        return ResponseEntity.ok(ApiResponse.ok("회원가입이 완료되었습니다.", response));
    }

    @Operation(summary = "가맹점 회원가입")
    @RequestBody(
            required = true,
            content = @Content(
                    mediaType = MediaType.MULTIPART_FORM_DATA_VALUE,
                    schema = @Schema(implementation = StoreSignupRequest.class)
            )
    )
    @PostMapping(value = "/store", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<LoginResponse>> signupStore(@Valid @ModelAttribute StoreSignupRequest request) {
        LoginResponse response = authService.signupStore(request);
        return ResponseEntity.ok(ApiResponse.ok("회원가입이 완료되었습니다.", response));
    }
}
