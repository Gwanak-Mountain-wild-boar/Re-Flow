package com.a103.backend.user.entity;

import com.a103.backend.account.entity.Account;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcType;
import org.hibernate.dialect.PostgreSQLEnumJdbcType;

import java.math.BigDecimal;

@Entity
@Table(name = "users")
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class User {
    @Id
    @Column(name = "user_id")
    private Integer userId;

    @OneToOne
    @MapsId
    @JoinColumn(name = "user_id")
    private Account account;

    @Column(name = "category_code", length = 6)
    private String categoryCode;

    @Enumerated(EnumType.STRING)
    @JdbcType(PostgreSQLEnumJdbcType.class)
    @Column(name = "role_type", nullable = false, columnDefinition = "user_role_type")
    private RoleType roleType;

    @Column(name = "name", nullable = false, length = 20)
    private String name;

    @Column(name = "email", nullable = false, length = 40)
    private String email;

    @Column(name = "bank_account", length = 30)
    private String bankAccount;

    @Column(name = "password_hash", nullable = false, length = 255)
    private String passwordHash;

    @Column(name = "pin_code_hash", nullable = false, length = 255)
    private String pinCodeHash;

    @Column(name = "region_code")
    private Integer regionCode;

    @Column(name = "latitude", precision = 7, scale = 4)
    private BigDecimal latitude;

    @Column(name = "longitude", precision = 7, scale = 4)
    private BigDecimal longitude;

    public enum RoleType {
        DONOR, BENEFICIARY, STORE
    }
}
