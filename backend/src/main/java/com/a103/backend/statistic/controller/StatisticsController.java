package com.a103.backend.statistic.controller;

import com.a103.backend.common.dto.ApiResponse;
import com.a103.backend.statistic.dto.response.MonthlyStatisticsResponse;
import com.a103.backend.statistic.service.StatisticsQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/statistics")
@RequiredArgsConstructor
public class StatisticsController {

    private final StatisticsQueryService statisticsQueryService;

    @GetMapping("/monthly")
    public ResponseEntity<ApiResponse<MonthlyStatisticsResponse>> getMonthlyStatistics(
            @RequestParam String period,
            @RequestParam(required = false) Integer regionId
    ) {
        MonthlyStatisticsResponse response =
                statisticsQueryService.getMonthlyStatistics(period, regionId);

        return ResponseEntity.ok(ApiResponse.ok(response));
    }
}