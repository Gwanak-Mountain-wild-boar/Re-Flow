package com.a103.backend.statistic.service;

import com.a103.backend.statistic.dto.redis.DailyStatisticsRedisDto;
import com.a103.backend.statistic.dto.response.MonthlyStatisticsResponse;
import com.a103.backend.statistic.entity.Statistics;
import com.a103.backend.statistic.repository.StatisticsRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class StatisticsQueryService {

    private static final DateTimeFormatter PERIOD_FORMATTER = DateTimeFormatter.ofPattern("yyMM");
    private static final DateTimeFormatter DAY_FORMATTER = DateTimeFormatter.ofPattern("yyMMdd");

    private final StatisticsRepository statisticsRepository;
    private final StatisticsRedisService statisticsRedisService;

    public MonthlyStatisticsResponse getMonthlyStatistics(String period, Integer regionId) {
        Long donationSum = statisticsRepository.sumDonationSumByPeriod(period, regionId);
        Integer donationCount = statisticsRepository.sumDonationCountByPeriod(period, regionId);
        BigDecimal tokenUsageSum = statisticsRepository.sumTokenUsageSumByPeriod(period, regionId);

        int beneficiaryCount = 0;
        int storeCount = 0;

        List<Statistics> snapshotCandidates = statisticsRepository.findLatestSnapshotCandidates(period, regionId);
        if (!snapshotCandidates.isEmpty()) {
            Statistics latest = snapshotCandidates.stream()
                    .max(Comparator.comparing(Statistics::getStatDay))
                    .orElse(snapshotCandidates.get(0));

            beneficiaryCount = latest.getBeneficiaryCount();
            storeCount = latest.getStoreCount();
        }

        String currentPeriod = LocalDate.now(ZoneId.of("Asia/Seoul")).format(PERIOD_FORMATTER);

        if (currentPeriod.equals(period)) {
            String today = LocalDate.now(ZoneId.of("Asia/Seoul")).format(DAY_FORMATTER);

            if (regionId != null) {
                DailyStatisticsRedisDto todayStat = statisticsRedisService.getDailyStats(today, regionId);
                donationSum += todayStat.getDonationSum();
                donationCount += todayStat.getDonationCount();
                tokenUsageSum = tokenUsageSum.add(todayStat.getTokenUsageSum());
            } else {
                Map<Integer, DailyStatisticsRedisDto> todayAll = statisticsRedisService.getAllDailyStats(today);
                for (DailyStatisticsRedisDto dto : todayAll.values()) {
                    donationSum += dto.getDonationSum();
                    donationCount += dto.getDonationCount();
                    tokenUsageSum = tokenUsageSum.add(dto.getTokenUsageSum());
                }
            }
        }

        return MonthlyStatisticsResponse.builder()
                .period(period)
                .regionId(regionId)
                .donationSum(donationSum)
                .donationCount(donationCount)
                .tokenUsageSum(tokenUsageSum)
                .beneficiaryCount(beneficiaryCount)
                .storeCount(storeCount)
                .build();
    }
}