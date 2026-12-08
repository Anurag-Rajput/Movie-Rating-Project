package com.javabrains.ratings.repository;

import com.javabrains.ratings.entity.RatingSagaOperationEntity;
import com.javabrains.ratings.entity.UserMovieRatingEntity;
import com.javabrains.ratings.model.Rating;
import com.javabrains.ratings.model.SagaOperationResult;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import org.springframework.stereotype.Repository;

@Repository
public class RatingsDataRepository {
    private final UserMovieRatingJpaRepository ratings;
    private final RatingSagaOperationJpaRepository operations;
    private final RatingMutationLockJpaRepository locks;

    public RatingsDataRepository(UserMovieRatingJpaRepository ratings,
            RatingSagaOperationJpaRepository operations, RatingMutationLockJpaRepository locks) {
        this.ratings = ratings;
        this.operations = operations;
        this.locks = locks;
    }

    public List<Rating> findRatings(String userId) {
        return ratings.findByUserIdOrderById(userId).stream()
                .map(entity -> new Rating(entity.getMovieId(), entity.getRating()))
                .collect(Collectors.toList());
    }

    public void seedSampleRatingsIfEmpty() {
        if (ratings.count() == 0) {
            seedUser("1", Arrays.asList(new Rating("550", 4), new Rating("603", 5), new Rating("13", 3)));
            seedUser("2", Arrays.asList(new Rating("550", 5), new Rating("155", 4)));
        }
    }

    public void lockRating(String userId, String movieId) {
        locks.ensureLock(userId, movieId);
        locks.findForUpdate(userId, movieId)
                .orElseThrow(() -> new IllegalStateException("Could not lock rating mutation"));
    }

    public SagaOperationResult findOperation(String sagaId) {
        return operations.findById(sagaId).map(this::toResult).orElse(null);
    }

    public Integer findRating(String userId, String movieId) {
        return ratings.findByUserIdAndMovieId(userId, movieId)
                .map(UserMovieRatingEntity::getRating).orElse(null);
    }

    public String findLastSagaId(String userId, String movieId) {
        return ratings.findByUserIdAndMovieId(userId, movieId)
                .map(UserMovieRatingEntity::getLastSagaId).orElse(null);
    }

    public void upsertRating(String userId, String movieId, int rating, String sagaId) {
        UserMovieRatingEntity entity = ratings.findByUserIdAndMovieId(userId, movieId)
                .orElseGet(() -> new UserMovieRatingEntity(userId, movieId, rating, sagaId));
        entity.setRating(rating);
        entity.setLastSagaId(sagaId);
        ratings.save(entity);
    }

    public void insertOperation(String sagaId, String userId, String movieId, int requestedRating,
            Integer previousRating, boolean previousRatingPresent, String previousSagaId, String status) {
        operations.save(new RatingSagaOperationEntity(sagaId, userId, movieId, requestedRating,
                previousRating, previousRatingPresent, previousSagaId, status));
    }

    public void updateOperationStatus(String sagaId, String status) {
        RatingSagaOperationEntity operation = operations.findById(sagaId)
                .orElseThrow(() -> new IllegalStateException("Rating operation not found: " + sagaId));
        operation.setStatus(status);
        operations.save(operation);
    }

    public void deleteRating(String userId, String movieId, String sagaId) {
        Optional<UserMovieRatingEntity> rating = ratings.findByUserIdAndMovieId(userId, movieId);
        rating.filter(entity -> sagaId.equals(entity.getLastSagaId())).ifPresent(ratings::delete);
    }

    private void seedUser(String userId, List<Rating> sampleRatings) {
        for (Rating rating : sampleRatings) {
            ratings.save(new UserMovieRatingEntity(userId, rating.getMovieId(), rating.getRating(), null));
        }
    }

    private SagaOperationResult toResult(RatingSagaOperationEntity entity) {
        return new SagaOperationResult(entity.getSagaId(), entity.getUserId(), entity.getMovieId(),
                entity.getRequestedRating(), entity.getPreviousRating(), entity.isPreviousRatingPresent(),
                entity.getPreviousSagaId(), entity.getStatus());
    }
}
