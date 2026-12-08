package com.javabrains.catalog.service;

import java.util.ArrayList;
import java.util.List;
import com.javabrains.catalog.model.CatalogItem;
import com.javabrains.catalog.model.CatalogResponse;
import com.javabrains.catalog.model.MovieInfo;
import com.javabrains.catalog.model.Rating;
import com.javabrains.catalog.model.UserRatings;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
public class CatalogService {
    private final RestClient restClient;

    public CatalogService(RestClient restClient) {
        this.restClient = restClient;
    }

    public CatalogResponse getCatalog(String userId) {
        UserRatings ratings = restClient.get()
                .uri("http://ratings-data-service/ratingsdata/users/{userId}", userId)
                .retrieve()
                .body(UserRatings.class);
        if (ratings == null || ratings.getUserRatings() == null) {
            throw new IllegalStateException("Ratings service returned an empty response for user " + userId);
        }

        List<CatalogItem> catalog = new ArrayList<>();
        for (Rating rating : ratings.getUserRatings()) {
            MovieInfo movie = restClient.get()
                    .uri("http://movie-info-service/movies/{movieId}", rating.getMovieId())
                    .retrieve()
                    .body(MovieInfo.class);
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
