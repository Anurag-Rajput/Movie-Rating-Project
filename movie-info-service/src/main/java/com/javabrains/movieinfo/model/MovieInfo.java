package com.javabrains.movieinfo.model;

public class MovieInfo {
    private String movieId;
    private String name;
    private String overview;
    private String posterPath;
    private double averageRating;
    private int ratingCount;

    public MovieInfo() {
    }

    public MovieInfo(String movieId, String name, String overview, String posterPath) {
        this.movieId = movieId;
        this.name = name;
        this.overview = overview;
        this.posterPath = posterPath;
    }

    public MovieInfo(String movieId, String name, String overview, String posterPath,
            double averageRating, int ratingCount) {
        this(movieId, name, overview, posterPath);
        this.averageRating = averageRating;
        this.ratingCount = ratingCount;
    }

    public String getMovieId() {
        return movieId;
    }

    public void setMovieId(String movieId) {
        this.movieId = movieId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getOverview() {
        return overview;
    }

    public void setOverview(String overview) {
        this.overview = overview;
    }

    public String getPosterPath() {
        return posterPath;
    }

    public void setPosterPath(String posterPath) {
        this.posterPath = posterPath;
    }

    public double getAverageRating() {
        return averageRating;
    }

    public void setAverageRating(double averageRating) {
        this.averageRating = averageRating;
    }

    public int getRatingCount() {
        return ratingCount;
    }

    public void setRatingCount(int ratingCount) {
        this.ratingCount = ratingCount;
    }
}
