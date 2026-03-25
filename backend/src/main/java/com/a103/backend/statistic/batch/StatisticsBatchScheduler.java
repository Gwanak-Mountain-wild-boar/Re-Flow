package com.a103.backend.statistic.batch;

import java.time.LocalDate;
import java.time.ZoneId;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.JobParameters;
import org.springframework.batch.core.JobParametersBuilder;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class StatisticsBatchScheduler {

    private final JobLauncher jobLauncher;
    private final Job statisticsDailyJob;

    @Scheduled(cron = "0 5 0 * * *", zone = "Asia/Seoul")
    public void runDailyStatisticsJob() {
        LocalDate targetDate = LocalDate.now(ZoneId.of("Asia/Seoul")).minusDays(1);

        JobParameters params = new JobParametersBuilder()
                .addString("targetDay", targetDate.toString())
                .addLong("runAt", System.currentTimeMillis())
                .toJobParameters();

        try {
            jobLauncher.run(statisticsDailyJob, params);
            log.info("statisticsDailyJob started. targetDate={}", targetDate);
        } catch (Exception e) {
            log.error("statisticsDailyJob failed. targetDate={}", targetDate, e);
        }
    }
}