package com.javabrains.ratings.service;

import com.javabrains.ratings.model.Rating;
import com.javabrains.ratings.model.SagaOperationResult;
import com.javabrains.ratings.model.UserRatings;
import com.javabrains.ratings.repository.RatingsDataRepository;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class RatingsDataService implements ApplicationRunner {
    private final RatingsDataRepository repository;

    public RatingsDataService(RatingsDataRepository repository) {
        this.repository = repository;
    }

    @Override
    public void run(ApplicationArguments args) {
        repository.seedSampleRatingsIfEmpty();
    }

    public UserRatings getRatings(String userId) {
        List<Rating> ratings = repository.findRatings(userId);
        return new UserRatings(ratings == null ? Collections.emptyList() : ratings);
    }

    @Transactional
    public SagaOperationResult applyRating(String sagaId, String userId, String movieId, int rating) {
        validate(sagaId, userId, movieId, rating);
        repository.lockRating(userId, movieId);
        SagaOperationResult existing = repository.findOperation(sagaId);
        if (existing != null) {
            ensureSameCommand(existing, userId, movieId, rating);
            return existing;
        }

        Integer previousRating = repository.findRating(userId, movieId);
        String previousSagaId = repository.findLastSagaId(userId, movieId);
        repository.upsertRating(userId, movieId, rating, sagaId);
        repository.insertOperation(sagaId, userId, movieId, rating, previousRating,
                previousRating != null, previousSagaId, "APPLIED");
        return repository.findOperation(sagaId);
    }

    public SagaOperationResult getSagaOperation(String sagaId) {
        SagaOperationResult operation = repository.findOperation(sagaId);
        return operation == null ? SagaOperationResult.notFound(sagaId) : operation;
    }

    @Transactional
    public SagaOperationResult compensateRating(String sagaId) {
        SagaOperationResult operation = repository.findOperation(sagaId);
        if (operation == null || "COMPENSATED".equals(operation.getStatus())
                || "CONFLICT".equals(operation.getStatus())) {
            return operation == null ? SagaOperationResult.notFound(sagaId) : operation;
        }

        repository.lockRating(operation.getUserId(), operation.getMovieId());
        operation = repository.findOperation(sagaId);
        if ("COMPENSATED".equals(operation.getStatus()) || "CONFLICT".equals(operation.getStatus())) {
            return operation;
        }

        String currentSagaId = repository.findLastSagaId(operation.getUserId(), operation.getMovieId());
        if (!sagaId.equals(currentSagaId)) {
            repository.updateOperationStatus(sagaId, "CONFLICT");
            return repository.findOperation(sagaId);
        }

        if (operation.isPreviousRatingPresent()) {
            repository.upsertRating(operation.getUserId(), operation.getMovieId(),
                    operation.getPreviousRating(), operation.getPreviousSagaId());
        } else {
            repository.deleteRating(operation.getUserId(), operation.getMovieId(), sagaId);
        }
        repository.updateOperationStatus(sagaId, "COMPENSATED");
        return repository.findOperation(sagaId);
    }

    private void validate(String sagaId, String userId, String movieId, int rating) {
        if (sagaId == null || sagaId.trim().isEmpty() || sagaId.length() > 100
                || userId == null || userId.trim().isEmpty()
                || movieId == null || movieId.trim().isEmpty()
                || rating < 1 || rating > 5) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid rating saga command");
        }
    }

    private void ensureSameCommand(SagaOperationResult existing, String userId, String movieId, int rating) {
        if (!userId.equals(existing.getUserId()) || !movieId.equals(existing.getMovieId())
                || rating != existing.getRequestedRating()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Saga ID was already used for a different rating command");
        }
    }
}
