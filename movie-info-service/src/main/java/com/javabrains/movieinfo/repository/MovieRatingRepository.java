package com.javabrains.movieinfo.repository;

import com.javabrains.movieinfo.entity.MovieRatingContributionEntity;
import com.javabrains.movieinfo.entity.MovieRatingKey;
import com.javabrains.movieinfo.entity.MovieRatingSagaOperationEntity;
import com.javabrains.movieinfo.model.RatingSummary;
import com.javabrains.movieinfo.model.SagaOperationResult;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class MovieRatingRepository {
    private final MovieRatingContributionJpaRepository contributions;
    private final MovieRatingSagaOperationJpaRepository operations;
    private final MovieRatingMutationLockJpaRepository locks;

    public MovieRatingRepository(MovieRatingContributionJpaRepository contributions,
            MovieRatingSagaOperationJpaRepository operations, MovieRatingMutationLockJpaRepository locks) {
        this.contributions = contributions;
        this.operations = operations;
        this.locks = locks;
    }

    public RatingSummary getSummary(String movieId) {
        MovieRatingAggregate aggregate = contributions.getAggregateForMovie(movieId);
        return new RatingSummary(aggregate.getAverageRating(), aggregate.getRatingCount().intValue());
    }

    public void seedSampleContributionsIfEmpty() {
        if (contributions.count() == 0) {
            seed("1", "550", 4);
            seed("1", "603", 5);
            seed("1", "13", 3);
            seed("2", "550", 5);
            seed("2", "155", 4);
        }
    }

    public void lockContribution(String userId, String movieId) {
        locks.ensureLock(userId, movieId);
        locks.findForUpdate(userId, movieId)
                .orElseThrow(() -> new IllegalStateException("Could not lock movie rating contribution"));
    }

    public SagaOperationResult findOperation(String sagaId) {
        return operations.findById(sagaId).map(this::toResult).orElse(null);
    }

    public Integer findContribution(String userId, String movieId) {
        return contributions.findById(new MovieRatingKey(userId, movieId))
                .map(MovieRatingContributionEntity::getRating).orElse(null);
    }

    public String findLastSagaId(String userId, String movieId) {
        return contributions.findById(new MovieRatingKey(userId, movieId))
                .map(MovieRatingContributionEntity::getLastSagaId).orElse(null);
    }

    public void upsertContribution(String userId, String movieId, int rating, String sagaId) {
        MovieRatingKey key = new MovieRatingKey(userId, movieId);
        MovieRatingContributionEntity entity = contributions.findById(key)
                .orElseGet(() -> new MovieRatingContributionEntity(userId, movieId, rating, sagaId));
        entity.setRating(rating);
        entity.setLastSagaId(sagaId);
        contributions.save(entity);
    }

    public void insertOperation(String sagaId, String userId, String movieId, int requestedRating,
            Integer previousRating, boolean previousRatingPresent, String previousSagaId, String status) {
        operations.save(new MovieRatingSagaOperationEntity(sagaId, userId, movieId, requestedRating,
                previousRating, previousRatingPresent, previousSagaId, status));
    }

    public void updateOperationStatus(String sagaId, String status) {
        MovieRatingSagaOperationEntity operation = operations.findById(sagaId)
                .orElseThrow(() -> new IllegalStateException("Movie rating operation not found: " + sagaId));
        operation.setStatus(status);
        operations.save(operation);
    }

    public void deleteContribution(String userId, String movieId, String sagaId) {
        Optional<MovieRatingContributionEntity> contribution =
                contributions.findById(new MovieRatingKey(userId, movieId));
        contribution.filter(entity -> sagaId.equals(entity.getLastSagaId())).ifPresent(contributions::delete);
    }

    private void seed(String userId, String movieId, int rating) {
        contributions.save(new MovieRatingContributionEntity(userId, movieId, rating, null));
    }

    private SagaOperationResult toResult(MovieRatingSagaOperationEntity entity) {
        return new SagaOperationResult(entity.getSagaId(), entity.getUserId(), entity.getMovieId(),
                entity.getRequestedRating(), entity.getPreviousRating(), entity.isPreviousRatingPresent(),
                entity.getPreviousSagaId(), entity.getStatus());
    }
}
