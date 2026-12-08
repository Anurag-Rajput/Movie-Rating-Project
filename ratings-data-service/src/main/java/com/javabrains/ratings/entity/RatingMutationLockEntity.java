package com.javabrains.ratings.entity;

import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "rating_mutation_locks")
public class RatingMutationLockEntity {
    @EmbeddedId
    private RatingMutationLockId id;

    protected RatingMutationLockEntity() {
    }

    public RatingMutationLockEntity(RatingMutationLockId id) {
        this.id = id;
    }
}
