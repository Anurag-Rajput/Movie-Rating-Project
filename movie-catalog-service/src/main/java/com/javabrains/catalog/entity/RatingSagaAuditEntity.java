package com.javabrains.catalog.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "catalog_rating_saga_audit")
public class RatingSagaAuditEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "saga_id", nullable = false, length = 100)
    private String sagaId;

    @Column(nullable = false, length = 80)
    private String step;

    @Column(nullable = false, length = 32)
    private String status;

    @Column(length = 4000)
    private String details;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected RatingSagaAuditEntity() {
    }

    public RatingSagaAuditEntity(String sagaId, String step, String status, String details, Instant createdAt) {
        this.sagaId = sagaId;
        this.step = step;
        this.status = status;
        this.details = details;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public String getSagaId() {
        return sagaId;
    }

    public String getStep() {
        return step;
    }

    public String getStatus() {
        return status;
    }

    public String getDetails() {
        return details;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
