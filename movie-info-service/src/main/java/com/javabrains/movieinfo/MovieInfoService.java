package com.javabrains.movieinfo;

import java.net.URI;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import com.netflix.hystrix.contrib.javanica.annotation.HystrixCommand;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

@Service
public class MovieInfoService {
    private final RestTemplate restTemplate;
    private final String apiKey;
    private final Map<String, MovieInfo> sampleMovies;

    public MovieInfoService(RestTemplate restTemplate, MovieDbProperties properties) {
        this.restTemplate = restTemplate;
        this.apiKey = properties.getApiKey();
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

    @HystrixCommand(fallbackMethod = "getFallbackInfo")
    public MovieInfo getMovieInfo(String movieId) {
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

    public MovieInfo getFallbackInfo(String movieId, Throwable cause) {
        MovieInfo sample = sampleMovies.get(movieId);
        if (sample != null) {
            return sample;
        }
        return new MovieInfo(movieId, "Movie " + movieId,
                "Movie information is temporarily unavailable.", null);
    }
}
