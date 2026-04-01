package com.a103.backend.transaction.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.math.BigDecimal;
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
    @JdbcTypeCode(SqlTypes.NAMED_ENUM) // PostgreSQL enum 타입 매핑
    @Column(name = "transaction_type", nullable = false)
    private TransactionType transactionType;

    @Column(name = "token_amount", nullable = false)
    private BigDecimal tokenAmount;

    @Column(name = "period", nullable = false, length = 6)
    private String period;

    @Column(name = "onchain_tx_hash", nullable = false, length = 120)
    private String onchainTxHash;

    @Column(name = "idempotency_key", nullable = false, length = 64)
    private String idempotencyKey;

    @CreatedDate
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    public enum TransactionType {
        CHARGE, // 발급 (생성->기부자)
        REFUND, // 환전 (기부자->소각)
        DONATION, // 기부 (기부자->지역)
        PAYMENT, // 결제 (수혜자->가게)
        DISTRIBUTION, // 분배 (지역->수혜자)
        CARRYOVER, // 이월 (지역->지역)
        SETTLEMENT // 정산 (가게->소각)
    }
}
