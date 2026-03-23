package com.a103.backend.statistic.controller;

import com.a103.backend.statistic.dto.request.RegionDonationDetailRequest;
import com.a103.backend.common.dto.ValidationErrorResponse;
import com.a103.backend.statistic.dto.response.RegionDonationDetailResponse;
import com.a103.backend.statistic.dto.request.RegionDonationStatusRequest;
import com.a103.backend.statistic.dto.response.RegionDonationStatusResponse;
import com.a103.backend.statistic.service.InvalidStatisticPeriodException;
import com.a103.backend.statistic.service.StatisticService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Statistic API", description = "통계 조회 API")
@RestController
@RequiredArgsConstructor
@RequestMapping("/statistics")
public class StatisticController {

    private final StatisticService statisticService;

    @Operation(summary = "지역별 기부 현황 조회", description = "요청한 period(YYYYMM)를 기준으로 시도별 총 기부 금액과 수혜자 수를 조회합니다.")
    @PostMapping("/regions")
    public ResponseEntity<RegionDonationStatusResponse> getRegionDonationStatus(
            @Valid @RequestBody RegionDonationStatusRequest request
    ) {
        return ResponseEntity.ok(statisticService.getRegionDonationStatus(request.period()));
    }

    @Operation(summary = "지역 기부 상세 조회", description = "regionCode와 period(YYYYMM)를 기준으로 지역 기부 상세 정보를 조회합니다.")
    @PostMapping("/regions/detail")
    public ResponseEntity<?> getRegionDonationDetail(
            @Valid @RequestBody RegionDonationDetailRequest request
    ) {
        try {
            return ResponseEntity.ok(
                    statisticService.getRegionDonationDetail(request.regionCode(), request.period())
            );
        } catch (InvalidStatisticPeriodException exception) {
            return ResponseEntity.badRequest()
                    .body(new ValidationErrorResponse(exception.getReason()));
        }
    }
}
