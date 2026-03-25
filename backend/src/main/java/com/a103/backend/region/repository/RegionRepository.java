package com.a103.backend.region.repository;

import com.a103.backend.region.entity.Region;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RegionRepository extends JpaRepository<Region, Integer> {
    Optional<Region> findBySidoAndSigungu(String sido, String sigungu);

    @Query("""
            select distinct r.sido
            from Region r
            order by r.sido
            """)
    List<String> findDistinctSidoNames();

    @Query("""
            select r
            from Region r
            where r.sido = :sido
            order by r.sigungu
            """)
    List<Region> findBySidoOrderBySigungu(@Param("sido") String sido);
}
