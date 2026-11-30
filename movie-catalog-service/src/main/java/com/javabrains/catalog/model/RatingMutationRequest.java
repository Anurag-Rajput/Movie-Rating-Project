package com.javabrains.catalog.model;

public class RatingMutationRequest {
    private int rating;

    public RatingMutationRequest() {
    }

    public RatingMutationRequest(int rating) {
        this.rating = rating;
    }

    public int getRating() {
        return rating;
    }

    public void setRating(int rating) {
        this.rating = rating;
    }
}
