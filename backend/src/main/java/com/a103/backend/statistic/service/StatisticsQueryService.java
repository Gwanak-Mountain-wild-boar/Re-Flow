package com.a103.backend.statistic.service;

import com.a103.backend.statistic.dto.redis.DailyStatisticsRedisDto;
import com.a103.backend.statistic.dto.response.MonthlyStatisticsResponse;
import com.a103.backend.statistic.entity.Statistics;
import com.a103.backend.statistic.repository.StatisticsRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class StatisticsQueryService {

    private static final DateTimeFormatter PERIOD_FORMATTER = DateTimeFormatter.ofPattern("yyMM");
    private static final DateTimeFormatter DAY_FORMATTER = DateTimeFormatter.ofPattern("yyMMdd");

    private final StatisticsRepository statisticsRepository;
    private final StatisticsRedisService statisticsRedisService;

    public MonthlyStatisticsResponse getMonthlyRegionStatistics(String period, Integer regionId) {
        validatePeriod(period);

        Long donationSum = defaultLong(statisticsRepository.sumDonationSumByPeriodAndRegionId(period, regionId));
        Integer donationCount = defaultInt(statisticsRepository.sumDonationCountByPeriodAndRegionId(period, regionId));
        BigDecimal tokenUsageSum = defaultDecimal(statisticsRepository.sumTokenUsageSumByPeriodAndRegionId(period, regionId));

        int beneficiaryCount = 0;
        int storeCount = 0;

        List<Statistics> snapshots = statisticsRepository.findLatestRegionSnapshots(period, regionId);
        if (!snapshots.isEmpty()) {
            Statistics latest = snapshots.stream()
                    .max(Comparator.comparing(Statistics::getStatDay))
                    .orElse(snapshots.get(0));

            beneficiaryCount = latest.getBeneficiaryCount();
            storeCount = latest.getStoreCount();
        }

        if (isCurrentPeriod(period)) {
            String today = todayStatDay();
            DailyStatisticsRedisDto todayStat = statisticsRedisService.getDailyStats(today, regionId);

            donationSum += todayStat.getDonationSum();
            donationCount += todayStat.getDonationCount();
            tokenUsageSum = tokenUsageSum.add(todayStat.getTokenUsageSum());
        }

        return MonthlyStatisticsResponse.builder()
                .period(period)
                .regionId(regionId)
                .donationSum(donationSum)
                .donationCount(donationCount)
                .tokenUsageSum(tokenUsageSum.setScale(3, RoundingMode.HALF_UP))
                .beneficiaryCount(beneficiaryCount)
                .storeCount(storeCount)
                .build();
    }

    public MonthlyStatisticsResponse getMonthlyAllStatistics(String period) {
        validatePeriod(period);

        Long donationSum = defaultLong(statisticsRepository.sumDonationSumByPeriod(period));
        Integer donationCount = defaultInt(statisticsRepository.sumDonationCountByPeriod(period));
        BigDecimal tokenUsageSum = defaultDecimal(statisticsRepository.sumTokenUsageSumByPeriod(period));

        int beneficiaryCount = 0;
        int storeCount = 0;

        List<Statistics> snapshots = statisticsRepository.findLatestAllSnapshots(period);
        if (!snapshots.isEmpty()) {
            String latestDay = snapshots.stream()
                    .map(Statistics::getStatDay)
                    .max(String::compareTo)
                    .orElse(null);

            if (latestDay != null) {
                beneficiaryCount = snapshots.stream()
                        .filter(s -> latestDay.equals(s.getStatDay()))
                        .mapToInt(Statistics::getBeneficiaryCount)
                        .sum();

                storeCount = snapshots.stream()
                        .filter(s -> latestDay.equals(s.getStatDay()))
                        .mapToInt(Statistics::getStoreCount)
                        .sum();
            }
        }

        if (isCurrentPeriod(period)) {
            String today = todayStatDay();
            DailyStatisticsRedisDto todayAll = statisticsRedisService.getDailyAllStats(today);

            donationSum += todayAll.getDonationSum();
            donationCount += todayAll.getDonationCount();
            tokenUsageSum = tokenUsageSum.add(todayAll.getTokenUsageSum());
        }

        return MonthlyStatisticsResponse.builder()
                .period(period)
                .regionId(null)
                .donationSum(donationSum)
                .donationCount(donationCount)
                .tokenUsageSum(tokenUsageSum.setScale(3, RoundingMode.HALF_UP))
                .beneficiaryCount(beneficiaryCount)
                .storeCount(storeCount)
                .build();
    }

    private void validatePeriod(String period) {
        if (period == null || !period.matches("^\\d{4}$")) {
            throw new IllegalArgumentException("period는 yymm 형식이어야 합니다.");
        }

        int month = Integer.parseInt(period.substring(2, 4));
        if (month < 1 || month > 12) {
            throw new IllegalArgumentException("period의 월 값이 올바르지 않습니다.");
        }
    }

    private boolean isCurrentPeriod(String period) {
        String currentPeriod = LocalDate.now(ZoneId.of("Asia/Seoul")).format(PERIOD_FORMATTER);
        return currentPeriod.equals(period);
    }

    private String todayStatDay() {
        return LocalDate.now(ZoneId.of("Asia/Seoul")).format(DAY_FORMATTER);
    }

    private Long defaultLong(Long value) {
        return value == null ? 0L : value;
    }

    private Integer defaultInt(Integer value) {
        return value == null ? 0 : value;
    }

    private BigDecimal defaultDecimal(BigDecimal value) {
        return value == null
                ? BigDecimal.ZERO.setScale(3, RoundingMode.HALF_UP)
                : value.setScale(3, RoundingMode.HALF_UP);
    }
}