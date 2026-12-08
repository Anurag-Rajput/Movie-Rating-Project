package com.javabrains.catalog.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "catalog_rating_sagas")
public class RatingSagaEntity {
    @Id
    @Column(name = "saga_id", length = 100)
    private String sagaId;

    @Column(name = "user_id", nullable = false, length = 128)
    private String userId;

    @Column(name = "movie_id", nullable = false, length = 128)
    private String movieId;

    @Column(nullable = false)
    private int rating;

    @Column(nullable = false, length = 32)
    private String status;

    @Column(length = 4000)
    private String details;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected RatingSagaEntity() {
    }

    public RatingSagaEntity(String sagaId, String userId, String movieId, int rating,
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

    public void updateState(String status, String details, Instant updatedAt) {
        this.status = status;
        this.details = details;
        this.updatedAt = updatedAt;
    }

    public void updateDetails(String details, Instant updatedAt) {
        this.details = details;
        this.updatedAt = updatedAt;
    }
}
