package com.a103.backend.region.controller;

import com.a103.backend.common.dto.ApiResponse;
import com.a103.backend.common.dto.ValidationErrorResponse;
import com.a103.backend.region.dto.request.RegionCodeRequest;
import com.a103.backend.region.dto.response.*;
import com.a103.backend.region.service.RegionService;
import com.a103.backend.region.dto.request.RegionDonationDetailRequest;
import com.a103.backend.statistic.service.InvalidStatisticPeriodException;
import com.a103.backend.statistic.service.StatisticService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/region")
@RequiredArgsConstructor
public class RegionController {
    private final RegionService regionService;

    @Operation(summary = "시/도 목록 조회", description = "지역별 누적 통계 화면의 시/도 드롭다운 목록을 조회합니다.")
    @GetMapping("/sidos")
    public ResponseEntity<SidoListResponse> getSidos() {
        return ResponseEntity.ok(regionService.getSidos());
    }

    @Operation(summary = "시/군/구 목록 조회", description = "선택한 시/도의 시/군/구 드롭다운 목록을 조회합니다.")
    @GetMapping("/sidos/{sido}/sigungus")
    public ResponseEntity<SigunguListResponse> getSigungus(@PathVariable String sido) {
        return ResponseEntity.ok(regionService.getSigungus(sido));
    }

    @PostMapping("/code")
    public ResponseEntity<RegionCodeResponse> getRegionCode(@Valid @RequestBody RegionCodeRequest request) {
        return ResponseEntity.ok(regionService.findRegionCode(request.address()));
    }


    @Operation(summary = "시/도별 기부 현황 조회", description = "period(YYYYMM)를 기준으로 시/도별 기부 현황을 조회합니다.")
    @GetMapping("/{period}")
    public ResponseEntity<?> getRegionDonationStatus(@PathVariable Integer period) {
        try {
            RegionDonationStatusResponse response = regionService.getRegionDonationStatus(period);
            return ResponseEntity.ok(response);
        } catch (InvalidStatisticPeriodException exception) {
            return ResponseEntity.badRequest()
                    .body(new ValidationErrorResponse(exception.getReason()));
        }
    }

    @Operation(summary = "지역 누적 통계 조회", description = "regionCode를 기준으로 선택한 시/군/구의 누적 통계와 월별 추이를 조회합니다.")
    @PostMapping("/detail")
    public ResponseEntity<?> getRegionDonationDetail(
            @Valid @RequestBody RegionDonationDetailRequest request
    ) {
        try {
            return ResponseEntity.ok(regionService.getRegionDonationDetail(request.regionCode()));
        } catch (InvalidStatisticPeriodException exception) {
            return ResponseEntity.badRequest()
                    .body(new ValidationErrorResponse(exception.getReason()));
        }
    }

    @Operation(
            summary = "지역별 결제 내역 조회",
            description = "가맹점의 region_id 기준으로 특정 period(yyyyMM)의 PAYMENT 거래 내역을 조회합니다."
    )
    @GetMapping("/{regionId}/payments")
    public ResponseEntity<ApiResponse<RegionPaymentHistoryResponse>> getPaymentsByPeriod(
            @PathVariable Integer regionId,
            @RequestParam String period,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        RegionPaymentHistoryResponse response =
                regionService.getPaymentHistories(regionId, period, page, size);

        return ResponseEntity.ok(ApiResponse.ok(response));
    }
}
