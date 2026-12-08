package com.javabrains.catalog.repository;

import com.javabrains.catalog.entity.RatingSagaAuditEntity;
import com.javabrains.catalog.entity.RatingSagaEntity;
import com.javabrains.catalog.model.RatingSagaRecord;
import com.javabrains.catalog.model.SagaAuditEvent;
import java.time.Instant;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Repository
public class RatingSagaRepository {
    private static final int MAX_DETAILS_LENGTH = 4000;

    private final RatingSagaJpaRepository sagas;
    private final RatingSagaAuditJpaRepository auditEvents;

    public RatingSagaRepository(RatingSagaJpaRepository sagas, RatingSagaAuditJpaRepository auditEvents) {
        this.sagas = sagas;
        this.auditEvents = auditEvents;
    }

    @Transactional
    public RatingSagaRecord createOrLoad(String sagaId, String userId, String movieId, int rating) {
        RatingSagaEntity existing = sagas.findById(sagaId).orElse(null);
        if (existing != null) {
            return existingRecord(existing, userId, movieId, rating);
        }

        Instant now = Instant.now();
        RatingSagaEntity saga = new RatingSagaEntity(
                sagaId, userId, movieId, rating, "STARTED", "Saga accepted", now, now);
        sagas.saveAndFlush(saga);
        insertEvent(sagaId, "SAGA", "STARTED", "Saga accepted");
        return toRecord(saga);
    }

    @Transactional
    public void transition(String sagaId, String status, String step, String details) {
        RatingSagaEntity saga = findRequired(sagaId);
        saga.updateState(status, bounded(details), Instant.now());
        sagas.save(saga);
        insertEvent(sagaId, step, status, details);
    }

    @Transactional
    public void recordEvent(String sagaId, String step, String status, String details) {
        RatingSagaEntity saga = findRequired(sagaId);
        saga.updateDetails(bounded(details), Instant.now());
        sagas.save(saga);
        insertEvent(sagaId, step, status, details);
    }

    @Transactional(readOnly = true)
    public RatingSagaRecord findSaga(String sagaId) {
        return sagas.findById(sagaId).map(this::toRecord).orElse(null);
    }

    @Transactional(readOnly = true)
    public List<SagaAuditEvent> findEvents(String sagaId) {
        return auditEvents.findBySagaIdOrderById(sagaId).stream()
                .map(event -> new SagaAuditEvent(event.getId(), event.getSagaId(), event.getStep(),
                        event.getStatus(), event.getDetails(), event.getCreatedAt()))
                .toList();
    }

    private RatingSagaEntity findRequired(String sagaId) {
        return sagas.findById(sagaId)
                .orElseThrow(() -> new IllegalStateException("Saga not found while updating state: " + sagaId));
    }

    private RatingSagaRecord existingRecord(RatingSagaEntity existing, String userId, String movieId, int rating) {
        if (!userId.equals(existing.getUserId()) || !movieId.equals(existing.getMovieId())
                || rating != existing.getRating()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Idempotency key was already used for a different rating request");
        }
        return toRecord(existing);
    }

    private void insertEvent(String sagaId, String step, String status, String details) {
        auditEvents.save(new RatingSagaAuditEntity(
                sagaId, step, status, bounded(details), Instant.now()));
    }

    private String bounded(String details) {
        if (details != null && details.length() > MAX_DETAILS_LENGTH) {
            return details.substring(0, MAX_DETAILS_LENGTH);
        }
        return details;
    }

    private RatingSagaRecord toRecord(RatingSagaEntity saga) {
        return new RatingSagaRecord(saga.getSagaId(), saga.getUserId(), saga.getMovieId(), saga.getRating(),
                saga.getStatus(), saga.getDetails(), saga.getCreatedAt(), saga.getUpdatedAt());
    }
}
