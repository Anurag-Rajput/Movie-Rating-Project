package com.javabrains.catalog.model;

public class CatalogItem {
    private String name;
    private String overview;
    private String posterPath;
    private int rating;

    public CatalogItem() {
    }

    public CatalogItem(String name, String overview, String posterPath, int rating) {
        this.name = name;
        this.overview = overview;
        this.posterPath = posterPath;
        this.rating = rating;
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
}
