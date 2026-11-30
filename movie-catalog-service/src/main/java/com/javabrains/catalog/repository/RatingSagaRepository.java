package com.javabrains.catalog.repository;

import com.javabrains.catalog.model.RatingSagaRecord;
import com.javabrains.catalog.model.SagaAuditEvent;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Repository
public class RatingSagaRepository {
    private static final int MAX_DETAILS_LENGTH = 4000;

    private final JdbcTemplate jdbcTemplate;

    public RatingSagaRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Transactional
    public RatingSagaRecord createOrLoad(String sagaId, String userId, String movieId, int rating) {
        Instant now = Instant.now();
        try {
            jdbcTemplate.update(
                    "INSERT INTO catalog_rating_sagas "
                            + "(saga_id, user_id, movie_id, rating, status, details, created_at, updated_at) "
                            + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                    sagaId, userId, movieId, rating, "STARTED", "Saga accepted",
                    Timestamp.from(now), Timestamp.from(now));
            insertEvent(sagaId, "SAGA", "STARTED", "Saga accepted");
        } catch (DuplicateKeyException duplicate) {
            RatingSagaRecord existing = findSaga(sagaId);
            if (existing == null) {
                throw duplicate;
            }
            if (!userId.equals(existing.getUserId()) || !movieId.equals(existing.getMovieId())
                    || rating != existing.getRating()) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Idempotency key was already used for a different rating request");
            }
            return existing;
        }
        return findSaga(sagaId);
    }

    @Transactional
    public void transition(String sagaId, String status, String step, String details) {
        int updated = jdbcTemplate.update(
                "UPDATE catalog_rating_sagas SET status = ?, details = ?, updated_at = ? WHERE saga_id = ?",
                status, bounded(details), Timestamp.from(Instant.now()), sagaId);
        if (updated != 1) {
            throw new IllegalStateException("Saga not found while updating state: " + sagaId);
        }
        insertEvent(sagaId, step, status, details);
    }

    @Transactional
    public void recordEvent(String sagaId, String step, String status, String details) {
        jdbcTemplate.update(
                "UPDATE catalog_rating_sagas SET details = ?, updated_at = ? WHERE saga_id = ?",
                bounded(details), Timestamp.from(Instant.now()), sagaId);
        insertEvent(sagaId, step, status, details);
    }

    public RatingSagaRecord findSaga(String sagaId) {
        List<RatingSagaRecord> records = jdbcTemplate.query(
                "SELECT saga_id, user_id, movie_id, rating, status, details, created_at, updated_at "
                        + "FROM catalog_rating_sagas WHERE saga_id = ?",
                (resultSet, rowNumber) -> new RatingSagaRecord(
                        resultSet.getString("saga_id"),
                        resultSet.getString("user_id"),
                        resultSet.getString("movie_id"),
                        resultSet.getInt("rating"),
                        resultSet.getString("status"),
                        resultSet.getString("details"),
                        resultSet.getTimestamp("created_at").toInstant(),
                        resultSet.getTimestamp("updated_at").toInstant()),
                sagaId);
        return records.isEmpty() ? null : records.get(0);
    }

    public List<SagaAuditEvent> findEvents(String sagaId) {
        return jdbcTemplate.query(
                "SELECT id, saga_id, step, status, details, created_at "
                        + "FROM catalog_rating_saga_audit WHERE saga_id = ? ORDER BY id",
                (resultSet, rowNumber) -> new SagaAuditEvent(
                        resultSet.getLong("id"),
                        resultSet.getString("saga_id"),
                        resultSet.getString("step"),
                        resultSet.getString("status"),
                        resultSet.getString("details"),
                        resultSet.getTimestamp("created_at").toInstant()),
                sagaId);
    }

    private void insertEvent(String sagaId, String step, String status, String details) {
        jdbcTemplate.update(
                "INSERT INTO catalog_rating_saga_audit (saga_id, step, status, details, created_at) "
                        + "VALUES (?, ?, ?, ?, ?)",
                sagaId, step, status, bounded(details), Timestamp.from(Instant.now()));
    }

    private String bounded(String details) {
        if (details != null && details.length() > MAX_DETAILS_LENGTH) {
            return details.substring(0, MAX_DETAILS_LENGTH);
        }
        return details;
    }
}
