package com.javabrains.catalog.repository;

import com.javabrains.catalog.entity.RatingSagaAuditEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RatingSagaAuditJpaRepository extends JpaRepository<RatingSagaAuditEntity, Long> {
    List<RatingSagaAuditEntity> findBySagaIdOrderById(String sagaId);
}
