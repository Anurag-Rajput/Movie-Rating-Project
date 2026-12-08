package com.javabrains.ratings.repository;

import com.javabrains.ratings.entity.RatingSagaOperationEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RatingSagaOperationJpaRepository extends JpaRepository<RatingSagaOperationEntity, String> {
}
