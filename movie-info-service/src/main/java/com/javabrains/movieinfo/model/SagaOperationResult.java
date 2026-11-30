package com.javabrains.movieinfo.model;

public class SagaOperationResult {
    private String sagaId;
    private String userId;
    private String movieId;
    private int requestedRating;
    private Integer previousRating;
    private boolean previousRatingPresent;
    private String previousSagaId;
    private String status;

    public SagaOperationResult() {
    }

    public SagaOperationResult(String sagaId, String userId, String movieId, int requestedRating,
            Integer previousRating, boolean previousRatingPresent, String previousSagaId, String status) {
        this.sagaId = sagaId;
        this.userId = userId;
        this.movieId = movieId;
        this.requestedRating = requestedRating;
        this.previousRating = previousRating;
        this.previousRatingPresent = previousRatingPresent;
        this.previousSagaId = previousSagaId;
        this.status = status;
    }

    public static SagaOperationResult notFound(String sagaId) {
        return new SagaOperationResult(sagaId, null, null, 0, null, false, null, "NOT_FOUND");
    }

    public String getSagaId() {
        return sagaId;
    }

    public void setSagaId(String sagaId) {
        this.sagaId = sagaId;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getMovieId() {
        return movieId;
    }

    public void setMovieId(String movieId) {
        this.movieId = movieId;
    }

    public int getRequestedRating() {
        return requestedRating;
    }

    public void setRequestedRating(int requestedRating) {
        this.requestedRating = requestedRating;
    }

    public Integer getPreviousRating() {
        return previousRating;
    }

    public void setPreviousRating(Integer previousRating) {
        this.previousRating = previousRating;
    }

    public boolean isPreviousRatingPresent() {
        return previousRatingPresent;
    }

    public void setPreviousRatingPresent(boolean previousRatingPresent) {
        this.previousRatingPresent = previousRatingPresent;
    }

    public String getPreviousSagaId() {
        return previousSagaId;
    }

    public void setPreviousSagaId(String previousSagaId) {
        this.previousSagaId = previousSagaId;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
