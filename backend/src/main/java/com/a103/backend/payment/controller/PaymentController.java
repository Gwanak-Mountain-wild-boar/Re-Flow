package com.a103.backend.payment.controller;

import com.a103.backend.account.repository.AccountRepository;
import com.a103.backend.common.dto.ApiResponse;
import com.a103.backend.common.exception.BusinessException;
import com.a103.backend.payment.dto.request.PaymentRequest;
import com.a103.backend.payment.dto.response.PaymentResponse;
import com.a103.backend.payment.service.PaymentService;
import com.a103.backend.user.entity.User;
import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;



@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/payments")
public class PaymentController {
    private final PaymentService paymentService;

    @Operation(summary = "수혜자가 가맹점에 결제", description = "수혜자 지갑에서 가맹점 지갑으로 토큰 이동")
    @PostMapping("/pay")
    public ResponseEntity<ApiResponse<PaymentResponse>> pay(
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            Authentication authentication,
            @RequestBody PaymentRequest request
    ) {
        try {
            PaymentResponse response = paymentService.pay(authentication, request, idempotencyKey);
            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(ApiResponse.ok(response));
        } catch (BusinessException e) {
            return ResponseEntity.status(e.getStatus())
                    .body(ApiResponse.fail(HttpStatus.valueOf(e.getCode()), e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(ApiResponse.fail(HttpStatus.INTERNAL_SERVER_ERROR, "결제 처리 중 서버 오류가 발생했습니다."));
        }
    }

}
