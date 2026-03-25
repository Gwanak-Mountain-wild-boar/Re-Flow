package com.a103.backend.account.controller;

import com.a103.backend.account.dto.response.WalletBalanceErrorResponse;
import com.a103.backend.account.dto.response.WalletBalanceResponse;
import com.a103.backend.account.service.WalletException;
import com.a103.backend.account.service.WalletService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Wallet API", description = "지갑 조회 API")
@RestController
@RequiredArgsConstructor
@RequestMapping("/wallet")
public class WalletController {

    private final WalletService walletService;

    @Operation(summary = "지갑 잔액 조회", description = "Authorization 헤더의 access token 기준으로 계정 상태와 지갑 잔액을 조회합니다.")
    @GetMapping("/balance")
    public ResponseEntity<?> getWalletBalance(
            @Parameter(
                    description = "Bearer access token",
                    example = "Bearer eyJhbGciOiJIUzI1NiJ9..."
            )
            @RequestHeader(name = "Authorization", required = false) String authorizationHeader
    ) {
        try {
            WalletBalanceResponse response = walletService.getWalletBalance(authorizationHeader);
            return ResponseEntity.ok(response);
        } catch (WalletException exception) {
            return ResponseEntity.status(exception.getStatus())
                    .body(new WalletBalanceErrorResponse(exception.getCode(), exception.getMessage()));
        }
    }
}
