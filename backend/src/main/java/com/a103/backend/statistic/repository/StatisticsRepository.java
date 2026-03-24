package com.a103.backend.statistic.repository;

import com.a103.backend.statistic.entity.Statistics;
import com.a103.backend.statistic.entity.StatisticsId;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface StatisticsRepository extends JpaRepository<Statistics, StatisticsId> {

    interface RegionDonationSummaryProjection {
        Integer getRegionId();
        String getSido();
        Long getTotalAmount();
        Integer getBeneficiaryCount();
    }

    @Query(value = """
            SELECT
                r.region_id AS regionId,
                r.sido AS sido,
                COALESCE(SUM(s.donation_sum), 0) AS totalAmount,
                COALESCE(MAX(s.beneficiary_count), r.beneficiary_count) AS beneficiaryCount
            FROM regions r
            LEFT JOIN statistics s
                ON s.region_id = r.region_id
               AND s.period = :period
            GROUP BY r.region_id, r.sido, r.beneficiary_count
            ORDER BY r.region_id
            """, nativeQuery = true)
    List<RegionDonationSummaryProjection> findRegionDonationSummaries(@Param("period") String period);

    interface RegionDonationDetailProjection {
        Integer getRegionId();
        String getSido();
        String getSigungu();
        Long getTotalAmount();
        Integer getDonationCount();
        Integer getBeneficiaryCount();
        Integer getStoreCount();
    }

    @Query(value = """
            SELECT
                r.region_id AS regionId,
                r.sido AS sido,
                r.sigungu AS sigungu,
                COALESCE(SUM(s.donation_sum), 0) AS totalAmount,
                COALESCE(SUM(s.donation_count), 0) AS donationCount,
                COALESCE(MAX(s.beneficiary_count), r.beneficiary_count) AS beneficiaryCount,
                COALESCE(MAX(s.store_count), 0) AS storeCount
            FROM regions r
            LEFT JOIN statistics s
                ON s.region_id = r.region_id
            WHERE r.region_id = :regionId
            GROUP BY r.region_id, r.sido, r.sigungu, r.beneficiary_count
            """, nativeQuery = true)
    RegionDonationDetailProjection findRegionDonationDetail(@Param("regionId") Integer regionId);

    interface RegionDonationTrendProjection {
        String getPeriod();
        Long getDonationAmount();
        Integer getDonationCount();
        Integer getStoreCount();
    }

    @Query(value = """
            SELECT
                s.period AS period,
                COALESCE(SUM(s.donation_sum), 0) AS donationAmount,
                COALESCE(SUM(s.donation_count), 0) AS donationCount,
                COALESCE(MAX(s.store_count), 0) AS storeCount
            FROM statistics s
            WHERE s.region_id = :regionId
            GROUP BY s.period
            ORDER BY s.period
            """, nativeQuery = true)
    List<RegionDonationTrendProjection> findRegionDonationTrends(@Param("regionId") Integer regionId);

    Optional<Statistics> findByStatDayAndRegionId(String statDay, Integer regionId);

    @Query("""
        select coalesce(sum(s.donationSum), 0)
        from Statistics s
        where s.period = :period
          and s.regionId = :regionId
    """)
    Long sumDonationSumByPeriodAndRegionId(String period, Integer regionId);

    @Query("""
        select coalesce(sum(s.donationCount), 0)
        from Statistics s
        where s.period = :period
          and s.regionId = :regionId
    """)
    Integer sumDonationCountByPeriodAndRegionId(String period, Integer regionId);

    @Query("""
        select coalesce(sum(s.tokenUsageSum), 0)
        from Statistics s
        where s.period = :period
          and s.regionId = :regionId
    """)
    BigDecimal sumTokenUsageSumByPeriodAndRegionId(String period, Integer regionId);

    @Query("""
        select coalesce(sum(s.donationSum), 0)
        from Statistics s
        where s.period = :period
    """)
    Long sumDonationSumByPeriod(String period);

    @Query("""
        select coalesce(sum(s.donationCount), 0)
        from Statistics s
        where s.period = :period
    """)
    Integer sumDonationCountByPeriod(String period);

    @Query("""
        select coalesce(sum(s.tokenUsageSum), 0)
        from Statistics s
        where s.period = :period
    """)
    BigDecimal sumTokenUsageSumByPeriod(String period);

    @Query("""
        select s
        from Statistics s
        where s.period = :period
          and s.regionId = :regionId
        order by s.statDay desc
    """)
    List<Statistics> findLatestRegionSnapshots(String period, Integer regionId);

    @Query("""
        select s
        from Statistics s
        where s.period = :period
        order by s.statDay desc
    """)
    List<Statistics> findLatestAllSnapshots(String period);
}