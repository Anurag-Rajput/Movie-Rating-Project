package com.javabrains.movieinfo.model;

public class MovieInfo {
    private String movieId;
    private String name;
    private String overview;
    private String posterPath;

    public MovieInfo() {
    }

    public MovieInfo(String movieId, String name, String overview, String posterPath) {
        this.movieId = movieId;
        this.name = name;
        this.overview = overview;
        this.posterPath = posterPath;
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
}
