package com.javabrains.catalog.model;

public class RatingSubmissionRequest {
    private String movieId;
    private int rating;

    public RatingSubmissionRequest() {
    }

    public String getMovieId() {
        return movieId;
    }

    public void setMovieId(String movieId) {
        this.movieId = movieId;
    }

    public int getRating() {
        return rating;
    }

    public void setRating(int rating) {
        this.rating = rating;
    }
}
