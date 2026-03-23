package com.a103.backend.refund.controller;

import com.a103.backend.common.dto.ApiResponse;
import com.a103.backend.common.exception.BusinessException;
import com.a103.backend.refund.dto.request.RefundRequest;
import com.a103.backend.refund.dto.response.RefundResponse;
import com.a103.backend.refund.service.RefundService;
import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/charges")
public class RefundController {

    private final RefundService chargeRefundService;

    @Operation(
            summary = "기부자 충전 환불",
            description = "기부자가 현금으로 발급받은 토큰(CHARGE)을 환불하고 REFUND 거래를 생성"
    )
    @PostMapping("/refund")
    public ResponseEntity<ApiResponse<RefundResponse>> refund(
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            Authentication authentication,
            @RequestBody RefundRequest request
    ) {
        try {
            RefundResponse response =
                    chargeRefundService.refundCharge(authentication, request, idempotencyKey);

            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(ApiResponse.ok(response));

        } catch (BusinessException e) {
            return ResponseEntity.status(e.getStatus())
                    .body(ApiResponse.fail(e.getStatus(), e.getMessage()));

        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(ApiResponse.fail(
                            HttpStatus.INTERNAL_SERVER_ERROR,
                            "충전 환불 처리 중 서버 오류가 발생했습니다."
                    ));
        }
    }
}