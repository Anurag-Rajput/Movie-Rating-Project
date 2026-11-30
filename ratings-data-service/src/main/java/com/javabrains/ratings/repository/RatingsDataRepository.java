package com.javabrains.ratings.repository;

import com.javabrains.ratings.model.Rating;
import com.javabrains.ratings.model.SagaOperationResult;
import java.util.Arrays;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class RatingsDataRepository {
    private final JdbcTemplate jdbcTemplate;

    public RatingsDataRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<Rating> findRatings(String userId) {
        return jdbcTemplate.query(
                "SELECT movie_id, rating FROM user_movie_ratings WHERE user_id = ? ORDER BY id",
                (resultSet, rowNumber) -> new Rating(
                        resultSet.getString("movie_id"), resultSet.getInt("rating")),
                userId);
    }

    public void seedSampleRatingsIfEmpty() {
        Integer count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM user_movie_ratings", Integer.class);
        if (count != null && count == 0) {
            seedUser("1", Arrays.asList(new Rating("550", 4), new Rating("603", 5), new Rating("13", 3)));
            seedUser("2", Arrays.asList(new Rating("550", 5), new Rating("155", 4)));
        }
    }

    public void lockRating(String userId, String movieId) {
        jdbcTemplate.update(
                "MERGE INTO rating_mutation_locks (user_id, movie_id) KEY (user_id, movie_id) VALUES (?, ?)",
                userId, movieId);
        jdbcTemplate.queryForObject(
                "SELECT user_id FROM rating_mutation_locks WHERE user_id = ? AND movie_id = ? FOR UPDATE",
                String.class, userId, movieId);
    }

    public SagaOperationResult findOperation(String sagaId) {
        List<SagaOperationResult> operations = jdbcTemplate.query(
                "SELECT saga_id, user_id, movie_id, requested_rating, previous_rating, "
                        + "previous_rating_present, previous_saga_id, status "
                        + "FROM rating_saga_operations WHERE saga_id = ?",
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

    public Integer findRating(String userId, String movieId) {
        List<Integer> ratings = jdbcTemplate.query(
                "SELECT rating FROM user_movie_ratings WHERE user_id = ? AND movie_id = ?",
                (resultSet, rowNumber) -> resultSet.getInt("rating"), userId, movieId);
        return ratings.isEmpty() ? null : ratings.get(0);
    }

    public String findLastSagaId(String userId, String movieId) {
        List<String> sagaIds = jdbcTemplate.query(
                "SELECT last_saga_id FROM user_movie_ratings WHERE user_id = ? AND movie_id = ?",
                (resultSet, rowNumber) -> resultSet.getString("last_saga_id"), userId, movieId);
        return sagaIds.isEmpty() ? null : sagaIds.get(0);
    }

    public void upsertRating(String userId, String movieId, int rating, String sagaId) {
        jdbcTemplate.update(
                "MERGE INTO user_movie_ratings (user_id, movie_id, rating, last_saga_id) "
                        + "KEY (user_id, movie_id) VALUES (?, ?, ?, ?)",
                userId, movieId, rating, sagaId);
    }

    public void insertOperation(String sagaId, String userId, String movieId, int requestedRating,
            Integer previousRating, boolean previousRatingPresent, String previousSagaId, String status) {
        jdbcTemplate.update(
                "INSERT INTO rating_saga_operations "
                        + "(saga_id, user_id, movie_id, requested_rating, previous_rating, "
                        + "previous_rating_present, previous_saga_id, status) VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                sagaId, userId, movieId, requestedRating, previousRating, previousRatingPresent, previousSagaId, status);
    }

    public void updateOperationStatus(String sagaId, String status) {
        jdbcTemplate.update("UPDATE rating_saga_operations SET status = ? WHERE saga_id = ?", status, sagaId);
    }

    public void deleteRating(String userId, String movieId, String sagaId) {
        jdbcTemplate.update(
                "DELETE FROM user_movie_ratings WHERE user_id = ? AND movie_id = ? AND last_saga_id = ?",
                userId, movieId, sagaId);
    }

    private void seedUser(String userId, List<Rating> ratings) {
        for (Rating rating : ratings) {
            jdbcTemplate.update(
                    "INSERT INTO user_movie_ratings (user_id, movie_id, rating) VALUES (?, ?, ?)",
                    userId, rating.getMovieId(), rating.getRating());
        }
    }
}
