package com.a103.backend.statistic.batch;

import com.a103.backend.statistic.service.StatisticsBatchService;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.repeat.RepeatStatus;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;

@Configuration
@RequiredArgsConstructor
public class StatisticsBatchConfig {

    private final JobRepository jobRepository;
    private final PlatformTransactionManager transactionManager;
    private final StatisticsBatchService statisticsBatchService;

    @Bean
    public Job statisticsDailyJob() {
        return new JobBuilder("statisticsDailyJob", jobRepository)
                .start(statisticsDailyStep())
                .build();
    }

    @Bean
    public Step statisticsDailyStep() {
        return new StepBuilder("statisticsDailyStep", jobRepository)
                .tasklet((contribution, chunkContext) -> {
                    String targetDay = chunkContext.getStepContext()
                            .getStepExecution()
                            .getJobParameters()
                            .getString("targetDay");

                    statisticsBatchService.persistPreviousDayStatistics(LocalDate.parse(targetDay));
                    return RepeatStatus.FINISHED;
                }, transactionManager)
                .build();
    }
}