package com.javabrains.ratings.controller;

import com.javabrains.ratings.model.UserRatings;
import com.javabrains.ratings.service.RatingsDataService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class RatingsDataController {
    private final RatingsDataService ratingsDataService;

    public RatingsDataController(RatingsDataService ratingsDataService) {
        this.ratingsDataService = ratingsDataService;
    }

    @GetMapping("/ratingsdata/users/{userId}")
    public UserRatings getRatings(@PathVariable String userId) {
        return ratingsDataService.getRatings(userId);
    }
}
