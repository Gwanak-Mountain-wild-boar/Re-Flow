package com.a103.backend.statistic.dto.response;

import java.math.BigDecimal;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class MonthlyStatisticsResponse {

    private String period;
    private Integer regionId;
    private Long donationSum;
    private Integer donationCount;
    private BigDecimal tokenUsageSum;
    private Integer beneficiaryCount;
    private Integer storeCount;
}