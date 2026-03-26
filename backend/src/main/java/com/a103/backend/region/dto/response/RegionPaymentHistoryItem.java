package com.a103.backend.region.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class RegionPaymentHistoryItem {
    private Integer transactionId;
    private Integer beneficiaryId;
    private Integer storeId;
    private String storeName;
    private Integer regionId;
    private BigDecimal tokenAmount;
    private Long cashAmount;
    private String period;
    private String onchainTxHash;
    private LocalDateTime createdAt;
}