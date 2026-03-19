package com.a103.backend.issuance.controller;

import com.a103.backend.common.dto.ApiResponse;
import com.a103.backend.issuance.dto.request.IssuanceRequest;
import com.a103.backend.issuance.dto.response.IssuanceResponse;
import com.a103.backend.issuance.service.IssuanceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.Authentication;

@RestController
@RequestMapping("/api/v1/issuances")
@RequiredArgsConstructor
public class IssuanceController {

    private final IssuanceService issuanceService;

    @PostMapping
    public ApiResponse<IssuanceResponse> issueDonationToken(
            Authentication authentication,
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @Valid @RequestBody IssuanceRequest request
    ) throws Exception {
        IssuanceResponse response = issuanceService.issueDonationToken(authentication, request, idempotencyKey);
        return ApiResponse.ok("success", response);
    }
}