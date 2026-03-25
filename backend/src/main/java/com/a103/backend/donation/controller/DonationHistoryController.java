package com.a103.backend.donation.controller;

import com.a103.backend.donation.dto.response.DonationHistoryErrorResponse;
import com.a103.backend.donation.service.DonationHistoryException;
import com.a103.backend.donation.service.DonationHistoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Donation API", description = "Donation history API")
@RestController
@RequiredArgsConstructor
@RequestMapping("/donation/history")
public class DonationHistoryController {

    private final DonationHistoryService donationHistoryService;

    @Operation(summary = "Donation history list", description = "Returns the donation history list using the Authorization header.")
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

    @Operation(summary = "Donation detail", description = "Returns donation detail using the Authorization header and donationId path variable.")
    @GetMapping("/{donationId}")
    public ResponseEntity<?> getDonationDetail(
            @Parameter(description = "Bearer access token", example = "Bearer eyJhbGciOiJIUzI1NiJ9...")
            @RequestHeader(name = "Authorization", required = false) String authorizationHeader,
            @PathVariable Integer donationId
    ) {
        try {
            return ResponseEntity.ok(donationHistoryService.getDonationDetail(authorizationHeader, donationId));
        } catch (DonationHistoryException exception) {
            return ResponseEntity.status(exception.getStatus())
                    .body(new DonationHistoryErrorResponse(exception.getCode(), exception.getMessage()));
        }
    }
}
