package com.javabrains.catalog.model;

import java.util.ArrayList;
import java.util.List;

public class CatalogResponse {
    private String userId;
    private List<CatalogItem> catalog = new ArrayList<>();
    private boolean degraded;
    private String message;

    public CatalogResponse() {
    }

    public CatalogResponse(String userId, List<CatalogItem> catalog, boolean degraded, String message) {
        this.userId = userId;
        this.catalog = catalog;
        this.degraded = degraded;
        this.message = message;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public List<CatalogItem> getCatalog() {
        return catalog;
    }

    public void setCatalog(List<CatalogItem> catalog) {
        this.catalog = catalog;
    }

    public boolean isDegraded() {
        return degraded;
    }

    public void setDegraded(boolean degraded) {
        this.degraded = degraded;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
