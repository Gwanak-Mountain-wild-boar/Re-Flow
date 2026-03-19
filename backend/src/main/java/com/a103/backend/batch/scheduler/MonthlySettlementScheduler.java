package com.a103.backend.batch.scheduler;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.JobParameters;
import org.springframework.batch.core.JobParametersBuilder;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;

@Slf4j
@Component
@EnableScheduling
@RequiredArgsConstructor
public class MonthlySettlementScheduler {
    private final JobLauncher jobLauncher;
    private final Job monthlySettlementJob;

    @Scheduled(cron = "0 10 0 1 * ?")
    public void run() throws Exception {
        String period = YearMonth.now().minusMonths(1)
                .format(DateTimeFormatter.ofPattern("yyyyMM"));

        JobParameters params = new JobParametersBuilder()
                .addString("period", period)
                .addLocalDateTime("runAt", LocalDateTime.now())
                .toJobParameters();

        log.info("월말 정산 배치 시작 - period: {}", period);
        jobLauncher.run(monthlySettlementJob, params);
    }
}
