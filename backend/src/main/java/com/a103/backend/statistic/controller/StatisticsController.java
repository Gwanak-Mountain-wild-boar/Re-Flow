package com.a103.backend.statistic.controller;

import com.a103.backend.common.dto.ApiResponse;
import com.a103.backend.statistic.dto.response.MonthlyStatisticsResponse;
import com.a103.backend.statistic.service.StatisticsQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/statistics")
@RequiredArgsConstructor
public class StatisticsController {

    private final StatisticsQueryService statisticsQueryService;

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
}