package com.javabrains.catalog.repository;

import com.javabrains.catalog.entity.RatingSagaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RatingSagaJpaRepository extends JpaRepository<RatingSagaEntity, String> {
}
