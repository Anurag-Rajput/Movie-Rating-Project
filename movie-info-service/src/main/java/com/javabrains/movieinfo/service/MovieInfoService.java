package com.javabrains.movieinfo.service;

import java.net.URI;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import com.javabrains.movieinfo.config.MovieDbProperties;
import com.javabrains.movieinfo.model.MovieDbResponse;
import com.javabrains.movieinfo.model.MovieInfo;
import com.javabrains.movieinfo.model.RatingSummary;
import org.springframework.http.HttpStatus;
import io.github.resilience4j.bulkhead.annotation.Bulkhead;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.ratelimiter.annotation.RateLimiter;
import io.github.resilience4j.retry.annotation.Retry;
import io.github.resilience4j.timelimiter.annotation.TimeLimiter;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.util.UriComponentsBuilder;

@Service
public class MovieInfoService {
    private final RestTemplate restTemplate;
    private final String apiKey;
    private final Map<String, MovieInfo> sampleMovies;
    private final MovieRatingService movieRatingService;

    public MovieInfoService(RestTemplate restTemplate, MovieDbProperties properties,
            MovieRatingService movieRatingService) {
        this.restTemplate = restTemplate;
        this.apiKey = properties.getApiKey();
        this.movieRatingService = movieRatingService;
        Map<String, MovieInfo> movies = new HashMap<>();
        movies.put("550", new MovieInfo("550", "Fight Club",
                "An insomniac office worker and a soap maker form an underground fight club.", null));
        movies.put("603", new MovieInfo("603", "The Matrix",
                "A computer hacker learns the truth about his reality.", null));
        movies.put("13", new MovieInfo("13", "Forrest Gump",
                "The story of a man with a low IQ who achieves great things.", null));
        movies.put("155", new MovieInfo("155", "The Dark Knight",
                "Batman faces the Joker, a criminal mastermind in Gotham City.", null));
        this.sampleMovies = Collections.unmodifiableMap(movies);
    }

    @CircuitBreaker(name = "movieInfo", fallbackMethod = "getFallbackInfo")
    @Retry(name = "movieInfo")
    @RateLimiter(name = "movieInfo")
    @Bulkhead(name = "movieInfo", type = Bulkhead.Type.THREADPOOL, fallbackMethod = "getFallbackInfo")
    @TimeLimiter(name = "movieInfo")
    public CompletableFuture<MovieInfo> getMovieInfo(String movieId) {
        return CompletableFuture.supplyAsync(() -> withRatingSummary(loadMovieInfo(movieId)));
    }

    public void validateMovieId(String movieId) {
        if (apiKey.trim().isEmpty()) {
            if (!sampleMovies.containsKey(movieId)) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Movie not found: " + movieId);
            }
            return;
        }

        try {
            loadMovieInfo(movieId);
        } catch (HttpClientErrorException.NotFound notFound) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Movie not found: " + movieId);
        } catch (RestClientException failure) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "Movie database could not validate movie " + movieId);
        }
    }

    private MovieInfo loadMovieInfo(String movieId) {
        if (apiKey.trim().isEmpty()) {
            return sampleMovies.getOrDefault(movieId,
                    new MovieInfo(movieId, "Movie " + movieId, "Movie information is not configured.", null));
        }

        URI uri = UriComponentsBuilder.fromHttpUrl("https://api.themoviedb.org/3/movie/" + movieId)
                .queryParam("api_key", apiKey)
                .build()
                .encode()
                .toUri();
        MovieDbResponse response = restTemplate.getForObject(uri, MovieDbResponse.class);
        if (response == null) {
            throw new IllegalStateException("Movie database returned an empty response for " + movieId);
        }
        return new MovieInfo(movieId, response.getTitle(), response.getOverview(), response.getPosterPath());
    }

    public CompletableFuture<MovieInfo> getFallbackInfo(String movieId, Throwable cause) {
        MovieInfo sample = sampleMovies.get(movieId);
        if (sample != null) {
            return CompletableFuture.completedFuture(withRatingSummary(sample));
        }
        return CompletableFuture.completedFuture(withRatingSummary(new MovieInfo(movieId, "Movie " + movieId,
                "Movie information is temporarily unavailable.", null)));
    }

    private MovieInfo withRatingSummary(MovieInfo movie) {
        RatingSummary summary = movieRatingService.getSummary(movie.getMovieId());
        return new MovieInfo(movie.getMovieId(), movie.getName(), movie.getOverview(), movie.getPosterPath(),
                summary.getAverageRating(), summary.getRatingCount());
    }
}
