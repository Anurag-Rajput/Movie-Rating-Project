package com.javabrains.ratings.service;

import com.javabrains.ratings.model.Rating;
import com.javabrains.ratings.model.UserRatings;
import java.util.Arrays;
import java.util.Collections;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;

@Service
public class RatingsDataService {
    private final Map<String, UserRatings> ratingsByUser = new ConcurrentHashMap<>();

    public RatingsDataService() {
        ratingsByUser.put("1", new UserRatings(Arrays.asList(
                new Rating("550", 4),
                new Rating("603", 5),
                new Rating("13", 3))));
        ratingsByUser.put("2", new UserRatings(Arrays.asList(
                new Rating("550", 5),
                new Rating("155", 4))));
    }

    public UserRatings getRatings(String userId) {
        return ratingsByUser.getOrDefault(userId, new UserRatings(Collections.emptyList()));
    }
}
