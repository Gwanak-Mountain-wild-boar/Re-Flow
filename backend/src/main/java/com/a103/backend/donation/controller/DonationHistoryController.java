package com.a103.backend.donation.controller;

import com.a103.backend.donation.dto.response.DonationHistoryResponse;
import com.a103.backend.donation.dto.response.DonationHistoryErrorResponse;
import com.a103.backend.donation.service.DonationHistoryService;
import com.a103.backend.donation.service.DonationHistoryException;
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

@Tag(name = "Donation API", description = "기부 API")
@RestController
@RequiredArgsConstructor
@RequestMapping("/donations")
public class DonationHistoryController {

    private final DonationHistoryService donationHistoryService;

    @Operation(summary = "기부내역 목록 조회", description = "Authorization 헤더의 access token 기준으로 기부 내역 목록을 페이지네이션 조회합니다.")
    @GetMapping
    public ResponseEntity<?> getDonationHistories(
            @Parameter(description = "Bearer access token", example = "Bearer eyJhbGciOiJIUzI1NiJ9...")
            @RequestHeader(name = "Authorization", required = false) String authorizationHeader,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        try {
            return ResponseEntity.ok(donationHistoryService.getDonationHistories(authorizationHeader, page, size));
        } catch (DonationHistoryException exception) {
            return ResponseEntity.status(exception.getStatus())
                    .body(new DonationHistoryErrorResponse(exception.getCode(), exception.getMessage()));
        }
    }
}
