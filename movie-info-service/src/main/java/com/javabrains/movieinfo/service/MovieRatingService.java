package com.javabrains.movieinfo.service;

import com.javabrains.movieinfo.model.RatingSummary;
import com.javabrains.movieinfo.model.SagaOperationResult;
import com.javabrains.movieinfo.repository.MovieRatingRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class MovieRatingService implements ApplicationRunner {
    private final MovieRatingRepository repository;

    public MovieRatingService(MovieRatingRepository repository) {
        this.repository = repository;
    }

    @Override
    public void run(ApplicationArguments args) {
        repository.seedSampleContributionsIfEmpty();
    }

    public RatingSummary getSummary(String movieId) {
        return repository.getSummary(movieId);
    }

    @Transactional
    public SagaOperationResult applyRating(String sagaId, String userId, String movieId, int rating) {
        validate(sagaId, userId, movieId, rating);
        repository.lockContribution(userId, movieId);
        SagaOperationResult existing = repository.findOperation(sagaId);
        if (existing != null) {
            ensureSameCommand(existing, userId, movieId, rating);
            return existing;
        }

        Integer previousRating = repository.findContribution(userId, movieId);
        String previousSagaId = repository.findLastSagaId(userId, movieId);
        repository.upsertContribution(userId, movieId, rating, sagaId);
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

        repository.lockContribution(operation.getUserId(), operation.getMovieId());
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
            repository.upsertContribution(operation.getUserId(), operation.getMovieId(),
                    operation.getPreviousRating(), operation.getPreviousSagaId());
        } else {
            repository.deleteContribution(operation.getUserId(), operation.getMovieId(), sagaId);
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
