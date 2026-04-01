package com.a103.backend.fds.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcType;
import org.hibernate.dialect.PostgreSQLEnumJdbcType;

import java.time.LocalDateTime;

@Entity
@Table(name = "fds_log")
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FdsLog {

    @Id
    @Column(name = "transaction_id")
    private Long transactionId;

    @Enumerated(EnumType.STRING)
    @JdbcType(PostgreSQLEnumJdbcType.class)
    @Column(name = "status", nullable = false, columnDefinition = "fds_status")
    private FdsStatus status;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "appealed_at")
    private LocalDateTime appealedAt;

    @Column(name = "reviewed_at")
    private LocalDateTime reviewedAt;

    public enum FdsStatus {
        APPROVED, REJECTED, APPEALED
    }
}