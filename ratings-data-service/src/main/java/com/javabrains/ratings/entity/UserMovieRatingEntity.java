package com.javabrains.ratings.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "user_movie_ratings")
public class UserMovieRatingEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private String userId;

    @Column(name = "movie_id", nullable = false)
    private String movieId;

    @Column(nullable = false)
    private int rating;

    @Column(name = "last_saga_id")
    private String lastSagaId;

    protected UserMovieRatingEntity() {
    }

    public UserMovieRatingEntity(String userId, String movieId, int rating, String lastSagaId) {
        this.userId = userId;
        this.movieId = movieId;
        this.rating = rating;
        this.lastSagaId = lastSagaId;
    }

    public Long getId() {
        return id;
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
