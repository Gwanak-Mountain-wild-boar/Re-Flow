package com.a103.backend.transaction.repository;

import com.a103.backend.batch.dto.PaymentSummary;
import com.a103.backend.transaction.entity.Transaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface TransactionRepository extends JpaRepository<Transaction, Long> {
    @Query("""
            SELECT new com.a103.backend.batch.dto.PaymentSummary(
                t.receiverId,
                SUM(t.tokenAmount)
            )
            FROM Transaction t
            WHERE t.transactionType = 'PAYMENT'
              AND t.period = :period
            GROUP BY t.receiverId
            """)
    List<PaymentSummary> findPaymentSummaryByPeriod(@Param("period") String period);
}
