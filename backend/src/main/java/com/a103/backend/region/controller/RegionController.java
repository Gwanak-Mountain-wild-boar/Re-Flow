package com.a103.backend.region.controller;

import com.a103.backend.common.dto.ValidationErrorResponse;
import com.a103.backend.region.dto.request.RegionCodeRequest;
import com.a103.backend.region.dto.response.RegionCodeResponse;
import com.a103.backend.region.service.RegionService;
import com.a103.backend.region.dto.request.RegionDonationDetailRequest;
import com.a103.backend.region.dto.request.RegionDonationStatusRequest;
import com.a103.backend.region.dto.response.RegionDonationStatusResponse;
import com.a103.backend.statistic.service.InvalidStatisticPeriodException;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/regions")
@RequiredArgsConstructor
public class RegionController {
    private final RegionService regionService;

    @PostMapping("/code")
    public ResponseEntity<RegionCodeResponse> getRegionCode(@Valid @RequestBody RegionCodeRequest request) {
        return ResponseEntity.ok(regionService.findRegionCode(request.address()));
    }

    @Operation(summary = "지역별 기부 현황 조회", description = "요청한 period(YYYYMM)를 기준으로 시도별 총 기부 금액과 수혜자 수를 조회합니다.")
    @PostMapping
    public ResponseEntity<RegionDonationStatusResponse> getRegionDonationStatus(
            @Valid @RequestBody RegionDonationStatusRequest request
    ) {
        return ResponseEntity.ok(regionService.getRegionDonationStatus(request.period()));
    }

    @Operation(summary = "지역 기부 상세 조회", description = "regionCode와 period(YYYYMM)를 기준으로 지역 기부 상세 정보를 조회합니다.")
    @PostMapping("/detail")
    public ResponseEntity<?> getRegionDonationDetail(
            @Valid @RequestBody RegionDonationDetailRequest request
    ) {
        try {
            return ResponseEntity.ok(
                    regionService.getRegionDonationDetail(request.regionCode(), request.period())
            );
        } catch (InvalidStatisticPeriodException exception) {
            return ResponseEntity.badRequest()
                    .body(new ValidationErrorResponse(exception.getReason()));
        }
    }
}
