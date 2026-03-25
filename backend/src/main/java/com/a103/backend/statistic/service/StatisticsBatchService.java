package com.a103.backend.statistic.service;

import com.a103.backend.statistic.dto.redis.DailyStatisticsRedisDto;
import com.a103.backend.statistic.entity.Statistics;
import com.a103.backend.statistic.repository.StatisticsRepository;
import com.a103.backend.user.repository.UserRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class StatisticsBatchService {

    private static final DateTimeFormatter DAY_FORMATTER = DateTimeFormatter.ofPattern("yyMMdd");
    private static final DateTimeFormatter PERIOD_FORMATTER = DateTimeFormatter.ofPattern("yyMM");

    private final StatisticsRedisService statisticsRedisService;
    private final StatisticsRepository statisticsRepository;
    private final UserRepository userRepository;

    @Transactional
    public void persistPreviousDayStatistics(LocalDate targetDate) {
        String statDay = targetDate.format(DAY_FORMATTER);
        String period = targetDate.format(PERIOD_FORMATTER);

        Map<Integer, DailyStatisticsRedisDto> redisStats = statisticsRedisService.getAllDailyStats(statDay);

        if (redisStats.isEmpty()) {
            log.info("No statistics found in redis. statDay={}", statDay);

            try {
                statisticsRedisService.deleteDailyAllStats(statDay);
            } catch (Exception e) {
                log.warn("No region stats but failed to delete all key. statDay={}", statDay, e);
            }
            return;
        }

        Map<Integer, Integer> beneficiaryCountMap = new HashMap<>();
        userRepository.countBeneficiariesGroupedByRegion().forEach(row ->
                beneficiaryCountMap.put(row.getRegionCode(), row.getCount().intValue())
        );

        Map<Integer, Integer> storeCountMap = new HashMap<>();
        userRepository.countStoresGroupedByRegion().forEach(row ->
                storeCountMap.put(row.getRegionCode(), row.getCount().intValue())
        );

        for (Map.Entry<Integer, DailyStatisticsRedisDto> entry : redisStats.entrySet()) {
            Integer regionId = entry.getKey();
            DailyStatisticsRedisDto dto = entry.getValue();

            int beneficiaryCount = beneficiaryCountMap.getOrDefault(regionId, 0);
            int storeCount = storeCountMap.getOrDefault(regionId, 0);

            Statistics statistics = statisticsRepository.findByStatDayAndRegionId(statDay, regionId)
                    .orElseGet(() -> Statistics.builder()
                            .statDay(statDay)
                            .regionId(regionId)
                            .period(period)
                            .donationSum(0L)
                            .donationCount(0)
                            .tokenUsageSum(BigDecimal.ZERO.setScale(3, RoundingMode.HALF_UP))
                            .beneficiaryCount(0)
                            .storeCount(0)
                            .build());

            statistics.overwrite(
                    dto.getDonationSum(),
                    dto.getDonationCount(),
                    dto.getTokenUsageSum().setScale(3, RoundingMode.HALF_UP),
                    beneficiaryCount,
                    storeCount
            );

            statisticsRepository.save(statistics);
        }

        for (Integer regionId : redisStats.keySet()) {
            try {
                statisticsRedisService.deleteDailyStats(statDay, regionId);
            } catch (Exception e) {
                log.error("Failed to delete redis region statistics. statDay={}, regionId={}", statDay, regionId, e);
            }
        }

        try {
            statisticsRedisService.deleteDailyAllStats(statDay);
        } catch (Exception e) {
            log.error("Failed to delete redis all statistics. statDay={}", statDay, e);
        }
    }
}