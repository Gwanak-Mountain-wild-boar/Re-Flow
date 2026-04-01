package com.a103.backend.user.repository;

import com.a103.backend.user.entity.StoreCategory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface StoreCategoryRepository extends JpaRepository<StoreCategory, String> {
    Optional<StoreCategory> findByCategoryName(String categoryName);
}
