package com.javabrains.movieinfo.model;

public class RatingSummary {
    private final double averageRating;
    private final int ratingCount;

    public RatingSummary(double averageRating, int ratingCount) {
        this.averageRating = averageRating;
        this.ratingCount = ratingCount;
    }

    public double getAverageRating() {
        return averageRating;
    }

    public int getRatingCount() {
        return ratingCount;
    }
}
