package com.a103.backend.statistic.controller;

import com.a103.backend.common.dto.ApiResponse;
import com.a103.backend.statistic.dto.response.MonthlyStatisticsResponse;
import com.a103.backend.statistic.dto.response.StoreDailySalesResponse;
import com.a103.backend.statistic.dto.response.StoreMonthlySalesResponse;
import com.a103.backend.statistic.service.MerchantSalesRedisService;
import com.a103.backend.statistic.service.StatisticsQueryService;
import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/statistics")
@RequiredArgsConstructor
public class StatisticsController {

    private final StatisticsQueryService statisticsQueryService;
    private final MerchantSalesRedisService merchantSalesRedisService;

    @GetMapping("/monthly/region")
    public ResponseEntity<ApiResponse<MonthlyStatisticsResponse>> getMonthlyRegionStatistics(
            @RequestParam String period,
            @RequestParam Integer regionId
    ) {
        return ResponseEntity.ok(
                ApiResponse.ok(statisticsQueryService.getMonthlyRegionStatistics(period, regionId))
        );
    }

    @GetMapping("/monthly/all")
    public ResponseEntity<ApiResponse<MonthlyStatisticsResponse>> getMonthlyAllStatistics(
            @RequestParam String period
    ) {
        return ResponseEntity.ok(
                ApiResponse.ok(statisticsQueryService.getMonthlyAllStatistics(period))
        );
    }

    @Operation(
            summary = "가맹점 오늘 일매출 조회",
            description = "오늘 기준 특정 가맹점의 누적 일매출을 Redis에서 조회합니다. 원화와 토큰을 함께 반환합니다."
    )
    @GetMapping("/{storeUserId}/daily")
    public ResponseEntity<ApiResponse<StoreDailySalesResponse>> getTodaySales(
            @PathVariable Integer storeUserId
    ) {
        StoreDailySalesResponse response = merchantSalesRedisService.getTodaySales(storeUserId);
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    @Operation(
            summary = "가맹점 이번 달 월매출 조회",
            description = "이번 달 기준 특정 가맹점의 누적 월매출을 Redis에서 조회합니다. 원화와 토큰을 함께 반환합니다."
    )
    @GetMapping("/{storeUserId}/monthly")
    public ResponseEntity<ApiResponse<StoreMonthlySalesResponse>> getCurrentMonthSales(
            @PathVariable Integer storeUserId
    ) {
        StoreMonthlySalesResponse response = merchantSalesRedisService.getCurrentMonthSales(storeUserId);
        return ResponseEntity.ok(ApiResponse.ok(response));
    }
}