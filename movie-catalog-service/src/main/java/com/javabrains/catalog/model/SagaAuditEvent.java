package com.javabrains.catalog.model;

import java.time.Instant;

public class SagaAuditEvent {
    private long id;
    private String sagaId;
    private String step;
    private String status;
    private String details;
    private Instant createdAt;

    public SagaAuditEvent() {
    }

    public SagaAuditEvent(long id, String sagaId, String step, String status, String details, Instant createdAt) {
        this.id = id;
        this.sagaId = sagaId;
        this.step = step;
        this.status = status;
        this.details = details;
        this.createdAt = createdAt;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getSagaId() {
        return sagaId;
    }

    public void setSagaId(String sagaId) {
        this.sagaId = sagaId;
    }

    public String getStep() {
        return step;
    }

    public void setStep(String step) {
        this.step = step;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getDetails() {
        return details;
    }

    public void setDetails(String details) {
        this.details = details;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
