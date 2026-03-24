package com.a103.backend.statistic.dto.redis;

import java.math.BigDecimal;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class DailyStatisticsRedisDto {

    private String statDay;      // yymmdd
    private Integer regionId;
    private Long donationSum;
    private Integer donationCount;
    private BigDecimal tokenUsageSum;
}