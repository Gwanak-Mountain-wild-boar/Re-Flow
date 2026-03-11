package com.a103.backend.user.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "store_categories")
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StoreCategory {
    @Id
    @Column(name = "category_code", length = 6)
    private String categoryCode;

    @Column(name = "category_name", nullable = false, length = 20)
    private String categoryName;
}
