package com.a103.backend.statistic.repository;

import com.a103.backend.statistic.entity.Statistics;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StatisticsRepository extends JpaRepository<Statistics, String> {
}