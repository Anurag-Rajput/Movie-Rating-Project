package com.javabrains.catalog.model;

import java.time.Instant;

public class RatingSagaRecord {
    private String sagaId;
    private String userId;
    private String movieId;
    private int rating;
    private String status;
    private String details;
    private Instant createdAt;
    private Instant updatedAt;

    public RatingSagaRecord() {
    }

    public RatingSagaRecord(String sagaId, String userId, String movieId, int rating,
            String status, String details, Instant createdAt, Instant updatedAt) {
        this.sagaId = sagaId;
        this.userId = userId;
        this.movieId = movieId;
        this.rating = rating;
        this.status = status;
        this.details = details;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public String getSagaId() {
        return sagaId;
    }

    public String getUserId() {
        return userId;
    }

    public String getMovieId() {
        return movieId;
    }

    public int getRating() {
        return rating;
    }

    public String getStatus() {
        return status;
    }

    public String getDetails() {
        return details;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
