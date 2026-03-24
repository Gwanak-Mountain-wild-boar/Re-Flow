package com.a103.backend.transaction.repository;

import com.a103.backend.batch.dto.PaymentSummary;
import com.a103.backend.transaction.entity.Transaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface TransactionRepository extends JpaRepository<Transaction, Integer> {

    boolean existsByIdempotencyKey(String idempotencyKey);

    @Query("""
                select coalesce(sum(t.tokenAmount), 0)
                from Transaction t
                where t.receiverId = :receiverId
                  and (:period is null or t.period = :period)
                  and t.transactionType = :transactionType
            """)
    Long sumAmountByReceiverIdAndPeriodAndType(
            @Param("receiverId") Integer receiverId,
            @Param("period") String period,
            @Param("transactionType") Transaction.TransactionType transactionType
    );

    @Query("""
                select coalesce(sum(t.tokenAmount), 0)
                from Transaction t
                where t.senderId = :senderId
                  and (:period is null or t.period = :period)
                  and t.transactionType = :transactionType
            """)
    Long sumAmountBySenderIdAndPeriodAndType(
            @Param("senderId") Integer senderId,
            @Param("period") String period,
            @Param("transactionType") Transaction.TransactionType transactionType
    );

    @Query("""
                select coalesce(sum(t.tokenAmount), 0)
                from Transaction t
                where t.transactionType = :transactionType
                  and t.senderId = :senderId
                  and t.receiverId = :receiverId
                  and t.period = :period
            """)
    Long sumPaymentAmountBySenderIdAndReceiverIdAndPeriod(
            @Param("senderId") Integer senderId,
            @Param("receiverId") Integer receiverId,
            @Param("period") String period,
            @Param("transactionType") Transaction.TransactionType transactionType
    );

    @Query("""
            SELECT new com.a103.backend.batch.dto.PaymentSummary(
                t.receiverId,
                SUM(t.tokenAmount)
            )
            FROM Transaction t
            JOIN FdsLog f ON f.transactionId = t.transactionId
            WHERE t.transactionType = 'PAYMENT'
              AND t.period = :period
              AND f.status = com.a103.backend.fds.entity.FdsLog.FdsStatus.APPROVED
            GROUP BY t.receiverId
            """)
    List<PaymentSummary> findPaymentSummaryByPeriod(@Param("period") String period);

    Optional<Transaction> findByTransactionIdAndTransactionType(
            Integer transactionId,
            Transaction.TransactionType transactionType
    );

    Optional<Transaction> findByTransactionIdAndTransactionTypeAndSenderId(
            Integer transactionId,
            Transaction.TransactionType transactionType,
            Integer senderId
    );

    boolean existsBySenderIdAndReceiverIdAndTokenAmountAndPeriodAndTransactionType(
            Integer senderId,
            Integer receiverId,
            BigDecimal tokenAmount,
            String period,
            Transaction.TransactionType transactionType
    );

    Page<Transaction> findBySenderIdAndTransactionType(
            Integer senderId,
            Transaction.TransactionType transactionType,
            Pageable pageable
    );

    @Query("""
                select t
                from Transaction t
                where t.senderId = :senderId
                  and t.transactionType = :transactionType
                  and (:period is null or t.period = :period)
            """)
    Page<Transaction> findHistoryBySenderIdAndTypeAndPeriod(
            @Param("senderId") Integer senderId,
            @Param("transactionType") Transaction.TransactionType transactionType,
            @Param("period") String period,
            Pageable pageable
    );

    Page<Transaction> findByReceiverIdAndTransactionType(
            Integer receiverId,
            Transaction.TransactionType transactionType,
            Pageable pageable
    );

}
