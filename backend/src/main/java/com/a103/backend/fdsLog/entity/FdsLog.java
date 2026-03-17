package com.a103.backend.fdsLog.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "fds_log")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class FdsLog {

    @Id
    @Column(name = "transaction_id")
    private Integer transactionId;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private FdsStatus status;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Builder
    private FdsLog(Integer transactionId, FdsStatus status, LocalDateTime updatedAt) {
        this.transactionId = transactionId;
        this.status = status;
        this.updatedAt = updatedAt;
    }

    public static FdsLog pending(Integer transactionId) {
        return FdsLog.builder()
                .transactionId(transactionId)
                .status(FdsStatus.PENDING)
                .updatedAt(LocalDateTime.now())
                .build();
    }
}