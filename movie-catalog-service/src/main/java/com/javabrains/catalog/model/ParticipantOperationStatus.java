package com.javabrains.catalog.model;

public class ParticipantOperationStatus {
    private String sagaId;
    private String userId;
    private String movieId;
    private int requestedRating;
    private String status;

    public ParticipantOperationStatus() {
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

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
