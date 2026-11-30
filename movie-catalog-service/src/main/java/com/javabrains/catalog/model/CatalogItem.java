package com.javabrains.catalog.model;

public class CatalogItem {
    private String name;
    private String overview;
    private String posterPath;
    private int rating;
    private double averageRating;
    private int ratingCount;

    public CatalogItem() {
    }

    public CatalogItem(String name, String overview, String posterPath, int rating) {
        this.name = name;
        this.overview = overview;
        this.posterPath = posterPath;
        this.rating = rating;
    }

    public CatalogItem(String name, String overview, String posterPath, int rating,
            double averageRating, int ratingCount) {
        this(name, overview, posterPath, rating);
        this.averageRating = averageRating;
        this.ratingCount = ratingCount;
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

    public int getRating() {
        return rating;
    }

    public void setRating(int rating) {
        this.rating = rating;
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
