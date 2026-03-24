package com.a103.backend.statistic.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.math.RoundingMode;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@Table(name = "statistics")
@IdClass(StatisticsId.class)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Statistics {

    @Id
    @Column(name = "stat_day", length = 6, nullable = false)
    private String statDay; // yymmdd

    @Id
    @Column(name = "region_id", nullable = false)
    private Integer regionId;

    @Column(name = "period", length = 4, nullable = false)
    private String period; // yymm

    @Column(name = "donation_sum", nullable = false)
    private Long donationSum;

    @Column(name = "donation_count", nullable = false)
    private Integer donationCount;

    @Column(name = "token_usage_sum", precision = 8, scale = 3, nullable = false)
    private BigDecimal tokenUsageSum;

    @Column(name = "beneficiary_count", nullable = false)
    private Integer beneficiaryCount;

    @Column(name = "store_count", nullable = false)
    private Integer storeCount;

    @Builder
    public Statistics(
            String statDay,
            Integer regionId,
            String period,
            Long donationSum,
            Integer donationCount,
            BigDecimal tokenUsageSum,
            Integer beneficiaryCount,
            Integer storeCount
    ) {
        this.statDay = statDay;
        this.regionId = regionId;
        this.period = period;
        this.donationSum = donationSum;
        this.donationCount = donationCount;
        this.tokenUsageSum = normalize(tokenUsageSum);
        this.beneficiaryCount = beneficiaryCount;
        this.storeCount = storeCount;
    }

    public void overwrite(
            Long donationSum,
            Integer donationCount,
            BigDecimal tokenUsageSum,
            Integer beneficiaryCount,
            Integer storeCount
    ) {
        this.donationSum = donationSum;
        this.donationCount = donationCount;
        this.tokenUsageSum = normalize(tokenUsageSum);
        this.beneficiaryCount = beneficiaryCount;
        this.storeCount = storeCount;
    }

    private BigDecimal normalize(BigDecimal value) {
        return value == null
                ? BigDecimal.ZERO.setScale(3, RoundingMode.HALF_UP)
                : value.setScale(3, RoundingMode.HALF_UP);
    }
}