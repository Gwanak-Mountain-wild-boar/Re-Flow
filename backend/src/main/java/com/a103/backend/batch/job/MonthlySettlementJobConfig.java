package com.a103.backend.batch.job;

import com.a103.backend.batch.dto.PaymentSummary;
import com.a103.backend.batch.step.processor.SettlementProcessor;
import com.a103.backend.batch.step.reader.SettlementReader;
import com.a103.backend.batch.step.writer.SettlementWriter;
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
public class MonthlySettlementJobConfig {
    private final JobRepository jobRepository;
    private final PlatformTransactionManager transactionManager;
    private final SettlementReader settlementReader;
    private final SettlementProcessor settlementProcessor;
    private final SettlementWriter settlementWriter;

    @Bean
    public Job monthlySettlementJob() {
        return new JobBuilder("monthlySettlementJob", jobRepository)
                .start(settlementStep(null))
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
                .build();
    }
}
