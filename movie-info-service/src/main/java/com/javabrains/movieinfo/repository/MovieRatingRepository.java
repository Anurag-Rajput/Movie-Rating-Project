package com.javabrains.movieinfo.repository;

import com.javabrains.movieinfo.model.RatingSummary;
import com.javabrains.movieinfo.model.SagaOperationResult;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class MovieRatingRepository {
    private final JdbcTemplate jdbcTemplate;

    public MovieRatingRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public RatingSummary getSummary(String movieId) {
        return jdbcTemplate.queryForObject(
                "SELECT COALESCE(AVG(CAST(rating AS DOUBLE)), 0.0) AS average_rating, "
                        + "COUNT(*) AS rating_count "
                        + "FROM movie_rating_contributions WHERE movie_id = ?",
                (resultSet, rowNumber) -> new RatingSummary(
                        resultSet.getDouble("average_rating"), resultSet.getInt("rating_count")),
                movieId);
    }

    public void seedSampleContributionsIfEmpty() {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM movie_rating_contributions", Integer.class);
        if (count != null && count == 0) {
            seed("1", "550", 4);
            seed("1", "603", 5);
            seed("1", "13", 3);
            seed("2", "550", 5);
            seed("2", "155", 4);
        }
    }

    public void lockContribution(String userId, String movieId) {
        jdbcTemplate.update(
                "MERGE INTO movie_rating_mutation_locks (user_id, movie_id) KEY (user_id, movie_id) VALUES (?, ?)",
                userId, movieId);
        jdbcTemplate.queryForObject(
                "SELECT user_id FROM movie_rating_mutation_locks WHERE user_id = ? AND movie_id = ? FOR UPDATE",
                String.class, userId, movieId);
    }

    public SagaOperationResult findOperation(String sagaId) {
        List<SagaOperationResult> operations = jdbcTemplate.query(
                "SELECT saga_id, user_id, movie_id, requested_rating, previous_rating, "
                        + "previous_rating_present, previous_saga_id, status "
                        + "FROM movie_rating_saga_operations WHERE saga_id = ?",
                (resultSet, rowNumber) -> new SagaOperationResult(
                        resultSet.getString("saga_id"),
                        resultSet.getString("user_id"),
                        resultSet.getString("movie_id"),
                        resultSet.getInt("requested_rating"),
                        (Integer) resultSet.getObject("previous_rating"),
                        resultSet.getBoolean("previous_rating_present"),
                        resultSet.getString("previous_saga_id"),
                        resultSet.getString("status")),
                sagaId);
        return operations.isEmpty() ? null : operations.get(0);
    }

    public Integer findContribution(String userId, String movieId) {
        List<Integer> ratings = jdbcTemplate.query(
                "SELECT rating FROM movie_rating_contributions WHERE user_id = ? AND movie_id = ?",
                (resultSet, rowNumber) -> resultSet.getInt("rating"), userId, movieId);
        return ratings.isEmpty() ? null : ratings.get(0);
    }

    public String findLastSagaId(String userId, String movieId) {
        List<String> sagaIds = jdbcTemplate.query(
                "SELECT last_saga_id FROM movie_rating_contributions WHERE user_id = ? AND movie_id = ?",
                (resultSet, rowNumber) -> resultSet.getString("last_saga_id"), userId, movieId);
        return sagaIds.isEmpty() ? null : sagaIds.get(0);
    }

    public void upsertContribution(String userId, String movieId, int rating, String sagaId) {
        jdbcTemplate.update(
                "MERGE INTO movie_rating_contributions (user_id, movie_id, rating, last_saga_id) "
                        + "KEY (user_id, movie_id) VALUES (?, ?, ?, ?)",
                userId, movieId, rating, sagaId);
    }

    public void insertOperation(String sagaId, String userId, String movieId, int requestedRating,
            Integer previousRating, boolean previousRatingPresent, String previousSagaId, String status) {
        jdbcTemplate.update(
                "INSERT INTO movie_rating_saga_operations "
                        + "(saga_id, user_id, movie_id, requested_rating, previous_rating, "
                        + "previous_rating_present, previous_saga_id, status) VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                sagaId, userId, movieId, requestedRating, previousRating, previousRatingPresent,
                previousSagaId, status);
    }

    public void updateOperationStatus(String sagaId, String status) {
        jdbcTemplate.update("UPDATE movie_rating_saga_operations SET status = ? WHERE saga_id = ?",
                status, sagaId);
    }

    public void deleteContribution(String userId, String movieId, String sagaId) {
        jdbcTemplate.update(
                "DELETE FROM movie_rating_contributions WHERE user_id = ? AND movie_id = ? AND last_saga_id = ?",
                userId, movieId, sagaId);
    }

    private void seed(String userId, String movieId, int rating) {
        jdbcTemplate.update(
                "INSERT INTO movie_rating_contributions (user_id, movie_id, rating) VALUES (?, ?, ?)",
                userId, movieId, rating);
    }
}
