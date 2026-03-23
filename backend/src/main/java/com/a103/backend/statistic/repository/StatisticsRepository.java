package com.a103.backend.statistic.repository;

import com.a103.backend.statistic.entity.Statistics;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface StatisticsRepository extends JpaRepository<Statistics, String> {

    interface RegionDonationSummaryProjection {
        Integer getRegionId();
        String getSido();
        Long getTotalAmount();
        Integer getBeneficiaryCount();
    }

    @Query(value = """
            SELECT
                r.region_id AS regionId,
                r.province AS sido,
                COALESCE(SUM(s.donation_sum), 0) AS totalAmount,
                COALESCE(MAX(s.beneficiary_count), r.beneficiary_count) AS beneficiaryCount
            FROM regions r
            LEFT JOIN statistics s
                ON s.region_id = r.region_id
               AND s.period = :period
            GROUP BY r.region_id, r.province, r.beneficiary_count
            ORDER BY r.region_id
            """, nativeQuery = true)
    List<RegionDonationSummaryProjection> findRegionDonationSummaries(@Param("period") String period);
}
