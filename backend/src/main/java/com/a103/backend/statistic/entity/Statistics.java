package com.a103.backend.statistic.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@Table(name = "statistics")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Statistics {

    @Id
    @Column(name = "stat_day", length = 6, nullable = false)
    private String statDay;

    @Column(name = "period", length = 6, nullable = false)
    private String period;

    @Column(name = "region_id", nullable = false)
    private Integer regionId;

    @Column(name = "donation_sum", nullable = false)
    private Long donationSum;

    @Column(name = "donation_count", nullable = false)
    private Integer donationCount;

    @Column(name = "token_usage_sum", precision = 18, scale = 3, nullable = false)
    private BigDecimal tokenUsageSum;

    @Column(name = "beneficiary_count", nullable = false)
    private Integer beneficiaryCount;

    @Column(name = "store_count", nullable = false)
    private Integer storeCount;
}