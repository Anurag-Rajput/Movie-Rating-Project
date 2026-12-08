package com.javabrains.movieinfo.entity;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "movie_rating_contributions")
public class MovieRatingContributionEntity {
    @EmbeddedId
    private MovieRatingKey id;

    @Column(nullable = false)
    private int rating;

    @Column(name = "last_saga_id")
    private String lastSagaId;

    protected MovieRatingContributionEntity() {
    }

    public MovieRatingContributionEntity(String userId, String movieId, int rating, String lastSagaId) {
        this.id = new MovieRatingKey(userId, movieId);
        this.rating = rating;
        this.lastSagaId = lastSagaId;
    }

    public MovieRatingKey getId() {
        return id;
    }

    public int getRating() {
        return rating;
    }

    public void setRating(int rating) {
        this.rating = rating;
    }

    public String getLastSagaId() {
        return lastSagaId;
    }

    public void setLastSagaId(String lastSagaId) {
        this.lastSagaId = lastSagaId;
    }
}
