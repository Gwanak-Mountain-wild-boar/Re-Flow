package com.a103.backend.transaction.repository;

import com.a103.backend.batch.dto.PaymentSummary;
import com.a103.backend.region.dto.response.RegionPaymentHistoryItem;
import com.a103.backend.transaction.entity.Transaction;
import com.a103.backend.user.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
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
    BigDecimal sumTokenAmountByReceiverIdAndPeriodAndType(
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
    BigDecimal sumTokenAmountBySenderIdAndPeriodAndType(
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
    BigDecimal sumPaymentTokenAmountBySenderIdAndReceiverIdAndPeriod(
            @Param("senderId") Integer senderId,
            @Param("receiverId") Integer receiverId,
            @Param("period") String period,
            @Param("transactionType") Transaction.TransactionType transactionType
    );

    @Query(value = """
            SELECT t.receiver_id as storeId, SUM(t.token_amount) as totalTokenAmount
            FROM transactions t
            JOIN fds_log f ON f.transaction_id = t.transaction_id
            WHERE t.transaction_type = 'PAYMENT'
              AND t.period = :period
              AND f.status = 'APPROVED'
            GROUP BY t.receiver_id
            """, nativeQuery = true)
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

    @Query(
            value = """
                select new com.a103.backend.region.dto.response.RegionPaymentHistoryItem(
                    t.transactionId,
                    t.senderId,
                    t.receiverId,
                    u.name,
                    u.regionCode,
                    t.tokenAmount,
                    0L,
                    t.period,
                    t.onchainTxHash,
                    t.createdAt
                )
                from Transaction t
                join User u on t.receiverId = u.userId
                where t.transactionType = :transactionType
                  and u.roleType = :roleType
                  and u.regionCode = :regionId
                  and t.period = :period
                order by t.createdAt desc
                """,
            countQuery = """
                select count(t)
                from Transaction t
                join User u on t.receiverId = u.userId
                where t.transactionType = :transactionType
                  and u.roleType = :roleType
                  and u.regionCode = :regionId
                  and t.period = :period
                """
    )
    Page<RegionPaymentHistoryItem> findRegionPaymentHistories(
            @Param("regionId") Integer regionId,
            @Param("period") String period,
            @Param("transactionType") Transaction.TransactionType transactionType,
            @Param("roleType") User.RoleType roleType,
            Pageable pageable
    );
}