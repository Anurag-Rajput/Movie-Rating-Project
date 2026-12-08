package com.javabrains.movieinfo.repository;

public interface MovieRatingAggregate {
    Double getAverageRating();

    Long getRatingCount();
}
