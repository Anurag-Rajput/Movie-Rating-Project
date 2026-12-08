package com.javabrains.movieinfo.entity;

import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "movie_rating_mutation_locks")
public class MovieRatingMutationLockEntity {
    @EmbeddedId
    private MovieRatingKey id;

    protected MovieRatingMutationLockEntity() {
    }

    public MovieRatingMutationLockEntity(MovieRatingKey id) {
        this.id = id;
    }
}
