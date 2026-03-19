package com.a103.backend.region.entity;

import com.a103.backend.account.entity.Account;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "regions")
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Region {
    @Id
    @Column(name = "region_id")
    private Integer regionId;

    @OneToOne
    @MapsId
    @JoinColumn(name = "region_id")
    private Account account;

    @Column(name = "province", nullable = false, length = 20)
    private String province;

    @Column(name = "city_county_gu", nullable = false, length = 20)
    private String cityCountyGu;

    @Column(name = "beneficiary_count", nullable = false)
    private Integer beneficiaryCount;
}
