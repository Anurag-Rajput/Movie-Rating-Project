package com.javabrains.movieinfo.model;

import com.fasterxml.jackson.annotation.JsonProperty;

public class MovieDbResponse {
    private String title;
    private String overview;
    @JsonProperty("poster_path")
    private String posterPath;

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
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
}
