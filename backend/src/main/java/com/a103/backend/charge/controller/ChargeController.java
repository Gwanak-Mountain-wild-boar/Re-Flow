package com.a103.backend.charge.controller;

import com.a103.backend.common.dto.ApiResponse;
import com.a103.backend.charge.dto.request.ChargeRequest;
import com.a103.backend.charge.dto.response.ChargeResponse;
import com.a103.backend.charge.service.ChargeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/charge")
@RequiredArgsConstructor
public class ChargeController {

    private final ChargeService chargeService;

    @PostMapping
    public ApiResponse<ChargeResponse> issueDonationToken(
            @RequestHeader("Authorization") String authorizationHeader,
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @Valid @RequestBody ChargeRequest request
    ) throws Exception {
        ChargeResponse response = chargeService.issueDonationToken(
                authorizationHeader,
                request,
                idempotencyKey
        );
        return ApiResponse.ok(response);
    }
}