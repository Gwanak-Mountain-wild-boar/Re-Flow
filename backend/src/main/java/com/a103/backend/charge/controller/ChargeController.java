package com.a103.backend.charge.controller;

import com.a103.backend.common.dto.ApiResponse;
import com.a103.backend.charge.dto.request.ChargeRequest;
import com.a103.backend.charge.dto.response.ChargeResponse;
import com.a103.backend.charge.service.ChargeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.Authentication;

@RestController
@RequestMapping("/api/v1/issuances")
@RequiredArgsConstructor
public class ChargeController {

    private final ChargeService issuanceService;

    @PostMapping
    public ApiResponse<ChargeResponse> issueDonationToken(
            Authentication authentication,
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @Valid @RequestBody ChargeRequest request
    ) throws Exception {
        ChargeResponse response = issuanceService.issueDonationToken(authentication, request, idempotencyKey);
        return ApiResponse.ok(response);
    }
}