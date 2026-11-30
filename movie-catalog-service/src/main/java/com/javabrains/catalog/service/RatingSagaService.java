package com.javabrains.catalog.service;

import com.javabrains.catalog.model.ParticipantOperationStatus;
import com.javabrains.catalog.model.RatingSagaRecord;
import com.javabrains.catalog.model.RatingSagaView;
import com.javabrains.catalog.repository.RatingSagaRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

@Service
public class RatingSagaService {
    private static final String STARTED = "STARTED";
    private static final String MOVIE_VALIDATED = "MOVIE_VALIDATED";
    private static final String RATING_APPLIED = "RATING_APPLIED";
    private static final String MOVIE_INFO_PENDING = "MOVIE_INFO_PENDING";
    private static final String MOVIE_RATING_APPLIED = "MOVIE_RATING_APPLIED";
    private static final String COMPLETED = "COMPLETED";
    private static final String COMPENSATING = "COMPENSATING";
    private static final String COMPENSATED = "COMPENSATED";
    private static final String COMPENSATION_FAILED = "COMPENSATION_FAILED";
    private static final String FAILED = "FAILED";

    private final RatingSagaRepository repository;
    private final RatingsParticipantClient ratingsClient;
    private final MovieInfoParticipantClient movieInfoClient;

    public RatingSagaService(RatingSagaRepository repository, RatingsParticipantClient ratingsClient,
            MovieInfoParticipantClient movieInfoClient) {
        this.repository = repository;
        this.ratingsClient = ratingsClient;
        this.movieInfoClient = movieInfoClient;
    }

    public RatingSagaView submit(String sagaId, String userId, String movieId, int rating) {
        validate(sagaId, userId, movieId, rating);
        RatingSagaRecord saga = repository.createOrLoad(sagaId, userId, movieId, rating);

        if (isTerminal(saga.getStatus())) {
            return view(sagaId);
        }
        if (COMPENSATING.equals(saga.getStatus()) || COMPENSATION_FAILED.equals(saga.getStatus())) {
            return compensate(sagaId);
        }
        return executeForward(saga);
    }

    public RatingSagaView getSaga(String sagaId) {
        if (repository.findSaga(sagaId) == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Rating saga not found: " + sagaId);
        }
        return view(sagaId);
    }

    private RatingSagaView executeForward(RatingSagaRecord saga) {
        String sagaId = saga.getSagaId();
        if (STARTED.equals(saga.getStatus())) {
            try {
                movieInfoClient.validateMovie(saga.getMovieId());
            } catch (HttpClientErrorException.NotFound notFound) {
                repository.transition(sagaId, FAILED, "MOVIE_VALIDATION",
                        "Movie Info did not recognize movie " + saga.getMovieId());
                return view(sagaId);
            } catch (RestClientException failure) {
                return recoveryRequired(sagaId, "MOVIE_VALIDATION", failure);
            }
            repository.transition(sagaId, MOVIE_VALIDATED, "MOVIE_VALIDATION",
                    "Movie Info confirmed the movie exists");
        }

        ParticipantOperationStatus ratingOperation;
        try {
            ratingOperation = ratingsClient.getOperation(sagaId);
        } catch (RestClientException failure) {
            return recoveryRequired(sagaId, "RATINGS_STATUS", failure);
        }

        if ("NOT_FOUND".equals(statusOf(ratingOperation))) {
            try {
                ratingOperation = ratingsClient.apply(sagaId, saga.getUserId(), saga.getMovieId(), saga.getRating());
            } catch (RestClientException failure) {
                try {
                    ratingOperation = ratingsClient.getOperation(sagaId);
                } catch (RestClientException statusFailure) {
                    failure.addSuppressed(statusFailure);
                    return recoveryRequired(sagaId, "RATINGS_APPLY", failure);
                }
                if ("NOT_FOUND".equals(statusOf(ratingOperation))) {
                    repository.transition(sagaId, FAILED, "RATINGS_APPLY",
                            "Ratings Data did not apply the rating: " + describe(failure));
                    return view(sagaId);
                }
            }
        }

        String ratingsStatus = statusOf(ratingOperation);
        if ("COMPENSATED".equals(ratingsStatus)) {
            repository.transition(sagaId, COMPENSATED, "RATINGS_STATUS",
                    "Ratings Data reports the operation was already compensated");
            return view(sagaId);
        }
        if ("CONFLICT".equals(ratingsStatus)) {
            repository.transition(sagaId, COMPENSATION_FAILED, "RATINGS_STATUS",
                    "Ratings Data reports a conflicting later write; manual resolution is required");
            return view(sagaId);
        }
        if ("APPLIED".equals(ratingsStatus) && !matches(ratingOperation, saga)) {
            repository.transition(sagaId, COMPENSATION_FAILED, "RATINGS_STATUS",
                    "Ratings Data returned an operation with a different payload; manual resolution is required");
            return view(sagaId);
        }
        if (!"APPLIED".equals(ratingsStatus)) {
            repository.transition(sagaId, FAILED, "RATINGS_STATUS",
                    "Ratings Data returned an unexpected operation status: " + ratingsStatus);
            return view(sagaId);
        }
        if (!MOVIE_INFO_PENDING.equals(repository.findSaga(sagaId).getStatus())) {
            repository.transition(sagaId, RATING_APPLIED, "RATINGS_DATA", "User rating persisted");
        }

        ParticipantOperationStatus movieOperation;
        try {
            movieOperation = movieInfoClient.getOperation(sagaId);
        } catch (RestClientException failure) {
            return recoveryRequired(sagaId, "MOVIE_INFO_STATUS", failure);
        }

        if ("NOT_FOUND".equals(statusOf(movieOperation))) {
            repository.transition(sagaId, MOVIE_INFO_PENDING, "MOVIE_INFO",
                    "Applying movie rating contribution");
            try {
                movieOperation = movieInfoClient.apply(
                        sagaId, saga.getUserId(), saga.getMovieId(), saga.getRating());
            } catch (RestClientException failure) {
                try {
                    movieOperation = movieInfoClient.getOperation(sagaId);
                } catch (RestClientException statusFailure) {
                    failure.addSuppressed(statusFailure);
                    return recoveryRequired(sagaId, "MOVIE_INFO_APPLY", failure);
                }
                if ("NOT_FOUND".equals(statusOf(movieOperation))) {
                    repository.transition(sagaId, COMPENSATING, "MOVIE_INFO_APPLY",
                            "Movie Info did not apply the contribution: " + describe(failure));
                    return compensate(sagaId);
                }
            }
        }

        String movieStatus = statusOf(movieOperation);
        if ("COMPENSATED".equals(movieStatus) || "CONFLICT".equals(movieStatus)) {
            repository.transition(sagaId, COMPENSATING, "MOVIE_INFO_STATUS",
                    "Movie Info operation is " + movieStatus + "; rolling back the rating write");
            return compensate(sagaId);
        }
        if ("APPLIED".equals(movieStatus) && !matches(movieOperation, saga)) {
            repository.transition(sagaId, COMPENSATION_FAILED, "MOVIE_INFO_STATUS",
                    "Movie Info returned an operation with a different payload; manual resolution is required");
            return view(sagaId);
        }
        if (!"APPLIED".equals(movieStatus)) {
            return recoveryRequired(sagaId, "MOVIE_INFO_STATUS",
                    new IllegalStateException("Unexpected Movie Info operation status: " + movieStatus));
        }

        repository.transition(sagaId, MOVIE_RATING_APPLIED, "MOVIE_INFO", "Movie rating contribution persisted");
        repository.transition(sagaId, COMPLETED, "SAGA", "Both participant writes completed");
        return view(sagaId);
    }

    private RatingSagaView compensate(String sagaId) {
        if (!COMPENSATING.equals(repository.findSaga(sagaId).getStatus())) {
            repository.transition(sagaId, COMPENSATING, "COMPENSATION", "Starting reverse-order compensation");
        }

        ParticipantOperationStatus movieOperation;
        try {
            movieOperation = movieInfoClient.getOperation(sagaId);
        } catch (RestClientException failure) {
            return compensationFailed(sagaId, "MOVIE_INFO_STATUS", failure);
        }
        String movieStatus = statusOf(movieOperation);
        if ("APPLIED".equals(movieStatus)) {
            try {
                movieOperation = movieInfoClient.compensate(sagaId);
            } catch (RestClientException failure) {
                try {
                    movieOperation = movieInfoClient.getOperation(sagaId);
                } catch (RestClientException statusFailure) {
                    failure.addSuppressed(statusFailure);
                    return compensationFailed(sagaId, "MOVIE_INFO_COMPENSATE", failure);
                }
                if (!"COMPENSATED".equals(statusOf(movieOperation))) {
                    return compensationFailed(sagaId, "MOVIE_INFO_COMPENSATE", failure);
                }
            }
            if (!"COMPENSATED".equals(statusOf(movieOperation))) {
                return compensationConflict(sagaId, "MOVIE_INFO", statusOf(movieOperation));
            }
            repository.recordEvent(sagaId, "MOVIE_INFO_COMPENSATE", "SUCCEEDED",
                    "Movie Info contribution restored");
        } else if ("CONFLICT".equals(movieStatus)) {
            return compensationConflict(sagaId, "MOVIE_INFO", movieStatus);
        } else if (!"NOT_FOUND".equals(movieStatus) && !"COMPENSATED".equals(movieStatus)) {
            return compensationFailed(sagaId, "MOVIE_INFO_STATUS",
                    new IllegalStateException("Unexpected operation status: " + movieStatus));
        }

        ParticipantOperationStatus ratingOperation;
        try {
            ratingOperation = ratingsClient.getOperation(sagaId);
        } catch (RestClientException failure) {
            return compensationFailed(sagaId, "RATINGS_STATUS", failure);
        }
        String ratingStatus = statusOf(ratingOperation);
        if ("APPLIED".equals(ratingStatus)) {
            try {
                ratingOperation = ratingsClient.compensate(sagaId);
            } catch (RestClientException failure) {
                try {
                    ratingOperation = ratingsClient.getOperation(sagaId);
                } catch (RestClientException statusFailure) {
                    failure.addSuppressed(statusFailure);
                    return compensationFailed(sagaId, "RATINGS_COMPENSATE", failure);
                }
                if (!"COMPENSATED".equals(statusOf(ratingOperation))) {
                    return compensationFailed(sagaId, "RATINGS_COMPENSATE", failure);
                }
            }
            if (!"COMPENSATED".equals(statusOf(ratingOperation))) {
                return compensationConflict(sagaId, "RATINGS_DATA", statusOf(ratingOperation));
            }
            repository.recordEvent(sagaId, "RATINGS_COMPENSATE", "SUCCEEDED",
                    "Previous user rating restored");
        } else if ("CONFLICT".equals(ratingStatus)) {
            return compensationConflict(sagaId, "RATINGS_DATA", ratingStatus);
        } else if (!"NOT_FOUND".equals(ratingStatus) && !"COMPENSATED".equals(ratingStatus)) {
            return compensationFailed(sagaId, "RATINGS_STATUS",
                    new IllegalStateException("Unexpected operation status: " + ratingStatus));
        }

        repository.transition(sagaId, COMPENSATED, "SAGA", "All applied writes were compensated");
        return view(sagaId);
    }

    private RatingSagaView recoveryRequired(String sagaId, String step, Throwable failure) {
        repository.recordEvent(sagaId, step, "RECOVERY_REQUIRED",
                "Participant outcome is unknown; retry with the same Idempotency-Key. " + describe(failure));
        return view(sagaId);
    }

    private RatingSagaView compensationFailed(String sagaId, String step, Throwable failure) {
        repository.transition(sagaId, COMPENSATION_FAILED, step,
                "Compensation outcome is unresolved; retry with the same Idempotency-Key. " + describe(failure));
        return view(sagaId);
    }

    private RatingSagaView compensationConflict(String sagaId, String participant, String status) {
        repository.transition(sagaId, COMPENSATION_FAILED, participant + "_COMPENSATE",
                "Compensation refused to overwrite a newer update; participant status is " + status);
        return view(sagaId);
    }

    private RatingSagaView view(String sagaId) {
        RatingSagaRecord saga = repository.findSaga(sagaId);
        return new RatingSagaView(saga.getSagaId(), saga.getUserId(), saga.getMovieId(), saga.getRating(),
                saga.getStatus(), saga.getDetails(), repository.findEvents(sagaId));
    }

    private boolean isTerminal(String status) {
        return COMPLETED.equals(status) || COMPENSATED.equals(status) || FAILED.equals(status);
    }

    private String statusOf(ParticipantOperationStatus operation) {
        if (operation == null || operation.getStatus() == null) {
            return "INVALID_RESPONSE";
        }
        return operation.getStatus();
    }

    private boolean matches(ParticipantOperationStatus operation, RatingSagaRecord saga) {
        return saga.getSagaId().equals(operation.getSagaId())
                && saga.getUserId().equals(operation.getUserId())
                && saga.getMovieId().equals(operation.getMovieId())
                && saga.getRating() == operation.getRequestedRating();
    }

    private void validate(String sagaId, String userId, String movieId, int rating) {
        if (sagaId == null || sagaId.trim().isEmpty() || sagaId.length() > 100
                || userId == null || userId.trim().isEmpty()
                || movieId == null || movieId.trim().isEmpty()
                || rating < 1 || rating > 5) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Idempotency-Key, user ID, movie ID, and a rating from 1 to 5 are required");
        }
    }

    private String describe(Throwable failure) {
        String message = failure.getMessage();
        return failure.getClass().getSimpleName() + (message == null ? "" : ": " + message);
    }
}
