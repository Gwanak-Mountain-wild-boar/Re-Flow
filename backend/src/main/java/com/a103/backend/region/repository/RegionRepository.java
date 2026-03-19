package com.a103.backend.region.repository;

import com.a103.backend.region.entity.Region;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RegionRepository extends JpaRepository<Region, Integer> {
    Optional<Region> findByProvinceAndCityCountyGu(String province, String cityCountyGu);
}
