package com.javabrains.ratings.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.io.Serializable;
import java.util.Objects;

@Embeddable
public class RatingMutationLockId implements Serializable {
    @Column(name = "user_id", length = 128)
    private String userId;

    @Column(name = "movie_id", length = 128)
    private String movieId;

    protected RatingMutationLockId() {
    }

    public RatingMutationLockId(String userId, String movieId) {
        this.userId = userId;
        this.movieId = movieId;
    }

    public String getUserId() {
        return userId;
    }

    public String getMovieId() {
        return movieId;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof RatingMutationLockId that)) {
            return false;
        }
        return Objects.equals(userId, that.userId) && Objects.equals(movieId, that.movieId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(userId, movieId);
    }
}
