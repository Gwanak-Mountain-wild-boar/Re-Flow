package com.a103.backend.statistic.controller;

import com.a103.backend.common.dto.ValidationErrorResponse;
import com.a103.backend.statistic.dto.request.RegionDonationDetailRequest;
import com.a103.backend.statistic.dto.response.RegionDonationStatusResponse;
import com.a103.backend.statistic.service.InvalidStatisticPeriodException;
import com.a103.backend.statistic.service.StatisticService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Statistic API", description = "통계 조회 API")
@RestController
@RequiredArgsConstructor
@RequestMapping("/statistics")
public class StatisticController {

    private final StatisticService statisticService;

    @Operation(summary = "시/도별 기부 현황 조회", description = "period(YYYYMM)를 기준으로 시/도별 기부 현황을 조회합니다.")
    @GetMapping("/regions/{period}")
    public ResponseEntity<?> getRegionDonationStatus(@PathVariable Integer period) {
        try {
            RegionDonationStatusResponse response = statisticService.getRegionDonationStatus(period);
            return ResponseEntity.ok(response);
        } catch (InvalidStatisticPeriodException exception) {
            return ResponseEntity.badRequest()
                    .body(new ValidationErrorResponse(exception.getReason()));
        }
    }

    @Operation(summary = "지역 누적 통계 조회", description = "regionCode를 기준으로 선택한 시/군/구의 누적 통계와 월별 추이를 조회합니다.")
    @PostMapping("/regions/detail")
    public ResponseEntity<?> getRegionDonationDetail(
            @Valid @RequestBody RegionDonationDetailRequest request
    ) {
        try {
            return ResponseEntity.ok(statisticService.getRegionDonationDetail(request.regionCode()));
        } catch (InvalidStatisticPeriodException exception) {
            return ResponseEntity.badRequest()
                    .body(new ValidationErrorResponse(exception.getReason()));
        }
    }
}
