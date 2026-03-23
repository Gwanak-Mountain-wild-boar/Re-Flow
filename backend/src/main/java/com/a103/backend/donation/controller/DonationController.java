package com.a103.backend.donation.controller;

import com.a103.backend.blockchain.dto.request.DonateRequest;
import com.a103.backend.blockchain.dto.response.DonateTxResponse;
import com.a103.backend.common.dto.ApiResponse;
import com.a103.backend.common.exception.BusinessException;
import com.a103.backend.donation.service.DonationService;
import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/donations")
public class DonationController {

    private final DonationService donationService;

    @Operation(
            summary = "기부자 지역 기부",
            description = "기부자 지갑에서 지역 지갑으로 토큰을 기부하고 DONATION 거래를 생성"
    )
    @PostMapping
    public ResponseEntity<ApiResponse<DonateTxResponse>> donate(
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            Authentication authentication,
            @RequestBody DonateRequest request
    ) {
        try {
            DonateTxResponse response =
                    donationService.donate(authentication, request, idempotencyKey);

            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(ApiResponse.ok(response));

        } catch (BusinessException e) {
            return ResponseEntity.status(e.getStatus())
                    .body(ApiResponse.fail(e.getStatus(), e.getMessage()));

        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(ApiResponse.fail(
                            HttpStatus.INTERNAL_SERVER_ERROR,
                            "기부 처리 중 서버 오류가 발생했습니다."
                    ));
        }
    }
}