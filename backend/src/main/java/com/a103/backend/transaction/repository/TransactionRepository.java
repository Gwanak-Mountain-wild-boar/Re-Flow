package com.a103.backend.transaction.repository;

import com.a103.backend.transaction.entity.Transaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TransactionRepository extends JpaRepository<Transaction, Long> {
    boolean existsByIdempotencyKey(String idempotencyKey);

    @Query("""
        select coalesce(sum(t.tokenAmount), 0)
        from Transaction t
        where t.transactionType = com.a103.backend.transaction.domain.TransactionType.PAYMENT
          and t.senderId = :senderId
          and t.receiverId = :receiverId
          and t.period = :period
    """)
    Long sumPaymentAmountBySenderIdAndReceiverIdAndPeriod(
            @Param("senderId") Integer senderId,
            @Param("receiverId") Integer receiverId,
            @Param("period") String period
    );
}
