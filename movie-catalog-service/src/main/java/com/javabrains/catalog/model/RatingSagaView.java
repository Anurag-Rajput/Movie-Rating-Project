package com.javabrains.catalog.model;

import java.util.ArrayList;
import java.util.List;

public class RatingSagaView {
    private String sagaId;
    private String userId;
    private String movieId;
    private int rating;
    private String status;
    private String details;
    private List<SagaAuditEvent> events = new ArrayList<>();

    public RatingSagaView() {
    }

    public RatingSagaView(String sagaId, String userId, String movieId, int rating,
            String status, String details, List<SagaAuditEvent> events) {
        this.sagaId = sagaId;
        this.userId = userId;
        this.movieId = movieId;
        this.rating = rating;
        this.status = status;
        this.details = details;
        this.events = events;
    }

    public String getSagaId() {
        return sagaId;
    }

    public void setSagaId(String sagaId) {
        this.sagaId = sagaId;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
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

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getDetails() {
        return details;
    }

    public void setDetails(String details) {
        this.details = details;
    }

    public List<SagaAuditEvent> getEvents() {
        return events;
    }

    public void setEvents(List<SagaAuditEvent> events) {
        this.events = events;
    }
}
