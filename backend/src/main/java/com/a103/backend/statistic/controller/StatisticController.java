package com.a103.backend.statistic.controller;

import com.a103.backend.statistic.service.StatisticService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Statistic API", description = "통계 조회 API")
@RestController
@RequiredArgsConstructor
@RequestMapping("/regions")
public class StatisticController {

    private final StatisticService statisticService;


}
