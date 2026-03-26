package com.a103.backend.user.repository;

import com.a103.backend.user.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Integer> {
    Optional<User> findByEmail(String email);
    Optional<User> findByUserId(Integer userId);

    @Query("""
    SELECT u.account.walletAddress
    FROM User u
    WHERE u.roleType = com.a103.backend.user.entity.User.RoleType.BENEFICIARY
      AND u.regionCode = :regionId
    """)
    List<String> findBeneficiaryWalletAddressesByRegionId(@Param("regionId") Integer regionId);

    @Query("""
    SELECT u.userId
    FROM User u
    WHERE u.roleType = com.a103.backend.user.entity.User.RoleType.BENEFICIARY
      AND u.regionCode = :regionId
    """)
    List<Integer> findBeneficiaryIdsByRegionId(@Param("regionId") Integer regionId);

    interface RegionCountProjection {
        Integer getRegionCode();
        Long getCount();
    }

    @Query("""
    select u.regionCode as regionCode, count(u) as count
    from User u
    where u.roleType = com.a103.backend.user.entity.User.RoleType.BENEFICIARY
      and u.regionCode is not null
    group by u.regionCode
""")
    List<RegionCountProjection> countBeneficiariesGroupedByRegion();

    @Query("""
    select u.regionCode as regionCode, count(u) as count
    from User u
    where u.roleType = com.a103.backend.user.entity.User.RoleType.STORE
      and u.regionCode is not null
    group by u.regionCode
""")
    List<RegionCountProjection> countStoresGroupedByRegion();
}
