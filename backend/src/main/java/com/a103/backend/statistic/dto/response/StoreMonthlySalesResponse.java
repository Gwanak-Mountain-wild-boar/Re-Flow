package com.a103.backend.statistic.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StoreMonthlySalesResponse {
    private Integer storeUserId;
    private String statMonth;            // yyyyMM
    private Long salesAmountKrw;         // 원화
    private BigDecimal salesAmountToken; // 토큰
}