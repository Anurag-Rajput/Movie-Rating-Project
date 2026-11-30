package com.javabrains.catalog.service;

import java.util.ArrayList;
import java.util.List;
import com.javabrains.catalog.model.CatalogItem;
import com.javabrains.catalog.model.CatalogResponse;
import com.javabrains.catalog.model.MovieInfo;
import com.javabrains.catalog.model.Rating;
import com.javabrains.catalog.model.UserRatings;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

@Service
public class CatalogService {
    private final RestTemplate restTemplate;

    public CatalogService(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    public CatalogResponse getCatalog(String userId) {
        UserRatings ratings = restTemplate.getForObject(
                "http://ratings-data-service/ratingsdata/users/{userId}", UserRatings.class, userId);
        if (ratings == null || ratings.getUserRatings() == null) {
            throw new IllegalStateException("Ratings service returned an empty response for user " + userId);
        }

        List<CatalogItem> catalog = new ArrayList<>();
        for (Rating rating : ratings.getUserRatings()) {
            MovieInfo movie = restTemplate.getForObject(
                    "http://movie-info-service/movies/{movieId}", MovieInfo.class, rating.getMovieId());
            if (movie == null) {
                throw new IllegalStateException("Movie info service returned an empty response for movie "
                        + rating.getMovieId());
            }
            catalog.add(new CatalogItem(movie.getName(), movie.getOverview(),
                    movie.getPosterPath(), rating.getRating(),
                    movie.getAverageRating(), movie.getRatingCount()));
        }
        return new CatalogResponse(userId, catalog, false, "Catalog loaded");
    }
}
