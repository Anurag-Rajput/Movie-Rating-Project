package com.javabrains.ratings.model;

import java.util.ArrayList;
import java.util.List;

public class UserRatings {
    private List<Rating> userRatings = new ArrayList<>();

    public UserRatings() {
    }

    public UserRatings(List<Rating> userRatings) {
        this.userRatings = userRatings;
    }

    public List<Rating> getUserRatings() {
        return userRatings;
    }

    public void setUserRatings(List<Rating> userRatings) {
        this.userRatings = userRatings;
    }
}
