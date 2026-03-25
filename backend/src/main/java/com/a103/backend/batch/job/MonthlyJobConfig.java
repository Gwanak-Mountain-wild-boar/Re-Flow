package com.a103.backend.batch.job;

import com.a103.backend.batch.dto.DistributionResult;
import com.a103.backend.batch.dto.PaymentSummary;
import com.a103.backend.batch.listener.DistributionSkipListener;
import com.a103.backend.batch.listener.SettlementSkipListener;
import com.a103.backend.batch.step.processor.DistributionProcessor;
import com.a103.backend.batch.step.processor.SettlementProcessor;
import com.a103.backend.batch.step.reader.DistributionReader;
import com.a103.backend.batch.step.reader.SettlementReader;
import com.a103.backend.batch.step.writer.DistributionWriter;
import com.a103.backend.batch.step.writer.SettlementWriter;
import com.a103.backend.region.entity.Region;
import com.a103.backend.transaction.entity.Transaction;
import lombok.RequiredArgsConstructor;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.configuration.annotation.JobScope;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;

@Configuration
@RequiredArgsConstructor
public class MonthlyJobConfig {
    private final JobRepository jobRepository;
    private final PlatformTransactionManager transactionManager;
    private final SettlementReader settlementReader;
    private final SettlementProcessor settlementProcessor;
    private final SettlementWriter settlementWriter;
    private final DistributionReader distributionReader;
    private final DistributionProcessor distributionProcessor;
    private final DistributionWriter distributionWriter;
    private final DistributionSkipListener distributionSkipListener;
    private final SettlementSkipListener settlementSkipListener;

    @Bean
    public Job monthlyJob() {
        return new JobBuilder("monthlyJob", jobRepository)
                .start(distributionStep())
                .next(settlementStep(null))
                .build();
    }

    @Bean
    public Step distributionStep() {
        return new StepBuilder("distributionStep", jobRepository)
                .<Region, DistributionResult>chunk(10, transactionManager)
                .reader(distributionReader.reader())
                .processor(distributionProcessor)
                .writer(distributionWriter)
                .faultTolerant()
                .retry(Exception.class)
                .retryLimit(3)
                .skip(Exception.class)
                .skipLimit(10)
                .listener(distributionSkipListener)
                .build();
    }

    @Bean
    @JobScope
    public Step settlementStep(@Value("#{jobParameters['period']}") String period) {
        return new StepBuilder("settlementStep", jobRepository)
                .<PaymentSummary, Transaction>chunk(100, transactionManager)
                .reader(settlementReader.reader(period))
                .processor(settlementProcessor)
                .writer(settlementWriter)
                .faultTolerant()
                .retry(Exception.class)
                .retryLimit(3)
                .skip(Exception.class)
                .skipLimit(10)
                .listener(settlementSkipListener)
                .build();
    }
}
