package com.a103.backend.beneficiary.controller;

import com.a103.backend.beneficiary.dto.response.BeneficiaryHistoryErrorResponse;
import com.a103.backend.beneficiary.service.BeneficiaryHistoryException;
import com.a103.backend.beneficiary.service.BeneficiaryHistoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Beneficiary API", description = "수혜자 토큰 입출금 조회 API")
@RestController
@RequiredArgsConstructor
@RequestMapping("/beneficiary/history")
public class BeneficiaryHistoryController {

    private final BeneficiaryHistoryService beneficiaryHistoryService;

    @Operation(summary = "토큰 입출금 목록 조회", description = "Authorization 헤더의 access token 기준으로 수혜자 토큰 입출금 목록을 조회합니다.")
    @GetMapping
    public ResponseEntity<?> getBeneficiaryHistories(
            @Parameter(description = "Bearer access token", example = "Bearer eyJhbGciOiJIUzI1NiJ9...")
            @RequestHeader(name = "Authorization", required = false) String authorizationHeader,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String period
    ) {
        try {
            return ResponseEntity.ok(
                    beneficiaryHistoryService.getBeneficiaryHistories(authorizationHeader, page, size, period)
            );
        } catch (BeneficiaryHistoryException exception) {
            return ResponseEntity.status(exception.getStatus())
                    .body(new BeneficiaryHistoryErrorResponse(exception.getCode(), exception.getMessage()));
        }
    }
}
