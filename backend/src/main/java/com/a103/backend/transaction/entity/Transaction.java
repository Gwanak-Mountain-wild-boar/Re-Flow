package com.a103.backend.transaction.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

@Entity
@Table(name = "transactions")
@EntityListeners(AuditingEntityListener.class)
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Transaction {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "transaction_id")
    private Integer transactionId;

    @Column(name = "sender_id")
    private Integer senderId;

    @Column(name = "receiver_id")
    private Integer receiverId;

    @Enumerated(EnumType.STRING)
    @Column(name = "transaction_type", nullable = false)
    private TransactionType transactionType;

    @Column(name = "token_amount", nullable = false)
    private Long tokenAmount; // Integer로 수정해야됨

    @Column(name = "period", nullable = false, length = 6)
    private String period;

    @Column(name = "on_chain_tx_hash", nullable = false, length = 120)
    private String onChainTxHash;

    @Column(name = "idempotency_key", nullable = false, length = 64)
    private String idempotencyKey;

    @CreatedDate
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    public enum TransactionType {
        ISSUANCE, // 발급 (생성->기부자)
        EXCHANGE, // 환전 (기부자->소각)
        DONATION, // 기부 (기부자->지역)
        DONATION_CANCELLATION, // 기부취소 (지역->기부자)
        PAYMENT, // 결제 (수혜자->가게)
        DISTRIBUTION, // 분배 (지역->수혜자)
        CARRYOVER, // 이월 (지역->지역)
        EXPIRATION, // 만료 (수혜자->지역)
        SETTLEMENT // 정산 (가게->소각)
    }

    public static Transaction createPayment(
            Integer transactionId,
            Integer senderId,
            Integer receiverId,
            Long amount,
            String period,
            String txHash,
            String idempotencyKey,
            Integer accountId
    ) {
        return Transaction.builder()
                .transactionId(transactionId)
                .senderId(senderId)
                .receiverId(receiverId)
                .transactionType(TransactionType.PAYMENT)
                .tokenAmount(amount)
                .period(period)
                .onChainTxHash(txHash)
                .idempotencyKey(idempotencyKey)
                .createdAt(LocalDateTime.now())
                .build();
    }
}
