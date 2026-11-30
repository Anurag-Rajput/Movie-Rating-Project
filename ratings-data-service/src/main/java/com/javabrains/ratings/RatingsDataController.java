package com.javabrains.ratings;

import java.util.Arrays;
import java.util.Collections;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class RatingsDataController {
    private final Map<String, UserRatings> ratingsByUser = new ConcurrentHashMap<>();

    public RatingsDataController() {
        ratingsByUser.put("1", new UserRatings(Arrays.asList(
                new Rating("550", 4),
                new Rating("603", 5),
                new Rating("13", 3))));
        ratingsByUser.put("2", new UserRatings(Arrays.asList(
                new Rating("550", 5),
                new Rating("155", 4))));
    }

    @GetMapping("/ratingsdata/users/{userId}")
    public UserRatings getRatings(@PathVariable String userId) {
        return ratingsByUser.getOrDefault(userId, new UserRatings(Collections.emptyList()));
    }
}
