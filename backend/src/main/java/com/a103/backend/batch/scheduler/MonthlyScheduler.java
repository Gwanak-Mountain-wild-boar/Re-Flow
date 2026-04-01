package com.a103.backend.batch.scheduler;

import com.a103.backend.fds.service.FdsService;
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
public class MonthlyScheduler {
    private final JobLauncher jobLauncher;
    private final Job monthlyJob;
    private final FdsService fdsService;

    @Scheduled(cron = "0 10 0 1 * ?")
    public void run() throws Exception {
        String period = YearMonth.now().minusMonths(1)
                .format(DateTimeFormatter.ofPattern("yyyyMM"));

        // 1단계: FDS 분석 API 호출
        log.info("FDS 분석 시작 - period: {}", period);
        fdsService.analyze(period);

        // 2단계: 배치 실행
        JobParameters params = new JobParametersBuilder()
                .addString("period", period)
                .addLocalDateTime("runAt", LocalDateTime.now())
                .toJobParameters();

        log.info("월말 배치 시작 - period: {}", period);
        jobLauncher.run(monthlyJob, params);
    }
}
