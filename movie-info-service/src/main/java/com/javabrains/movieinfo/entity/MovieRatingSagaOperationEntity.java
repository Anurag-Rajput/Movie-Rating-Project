package com.javabrains.movieinfo.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "movie_rating_saga_operations")
public class MovieRatingSagaOperationEntity {
    @Id
    @Column(name = "saga_id", length = 100)
    private String sagaId;

    @Column(name = "user_id", nullable = false)
    private String userId;

    @Column(name = "movie_id", nullable = false)
    private String movieId;

    @Column(name = "requested_rating", nullable = false)
    private int requestedRating;

    @Column(name = "previous_rating")
    private Integer previousRating;

    @Column(name = "previous_rating_present", nullable = false)
    private boolean previousRatingPresent;

    @Column(name = "previous_saga_id")
    private String previousSagaId;

    @Column(nullable = false)
    private String status;

    protected MovieRatingSagaOperationEntity() {
    }

    public MovieRatingSagaOperationEntity(String sagaId, String userId, String movieId, int requestedRating,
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

    public String getSagaId() {
        return sagaId;
    }

    public String getUserId() {
        return userId;
    }

    public String getMovieId() {
        return movieId;
    }

    public int getRequestedRating() {
        return requestedRating;
    }

    public Integer getPreviousRating() {
        return previousRating;
    }

    public boolean isPreviousRatingPresent() {
        return previousRatingPresent;
    }

    public String getPreviousSagaId() {
        return previousSagaId;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
