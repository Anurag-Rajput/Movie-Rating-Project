package com.javabrains.movieinfo.controller;

import com.javabrains.movieinfo.model.MovieInfo;
import com.javabrains.movieinfo.model.MovieRatingMutationRequest;
import com.javabrains.movieinfo.model.SagaOperationResult;
import com.javabrains.movieinfo.service.MovieRatingService;
import com.javabrains.movieinfo.service.MovieInfoService;
import java.util.concurrent.CompletableFuture;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class MovieInfoController {
    private final MovieInfoService movieInfoService;
    private final MovieRatingService movieRatingService;

    public MovieInfoController(MovieInfoService movieInfoService, MovieRatingService movieRatingService) {
        this.movieInfoService = movieInfoService;
        this.movieRatingService = movieRatingService;
    }

    @GetMapping("/movies/{movieId}")
    public CompletableFuture<MovieInfo> getMovieInfo(@PathVariable String movieId) {
        return movieInfoService.getMovieInfo(movieId);
    }

    @GetMapping("/movies/{movieId}/exists")
    public ResponseEntity<Void> validateMovie(@PathVariable String movieId) {
        movieInfoService.validateMovieId(movieId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/movies/{movieId}/rating-contributions/sagas/{sagaId}")
    public SagaOperationResult applyRatingContribution(@PathVariable String movieId, @PathVariable String sagaId,
            @RequestBody MovieRatingMutationRequest request) {
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Rating request body is required");
        }
        validateRating(request);
        movieInfoService.validateMovieId(movieId);
        return movieRatingService.applyRating(sagaId, request.getUserId(), movieId, request.getRating());
    }

    @GetMapping("/rating-contributions/sagas/{sagaId}")
    public SagaOperationResult getSagaOperation(@PathVariable String sagaId) {
        return movieRatingService.getSagaOperation(sagaId);
    }

    @PostMapping("/rating-contributions/sagas/{sagaId}/compensate")
    public SagaOperationResult compensateRatingContribution(@PathVariable String sagaId) {
        return movieRatingService.compensateRating(sagaId);
    }

    private void validateRating(MovieRatingMutationRequest request) {
        if (request == null || request.getUserId() == null || request.getUserId().trim().isEmpty()
                || request.getRating() < 1 || request.getRating() > 5) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "A user ID and a rating between 1 and 5 are required");
        }
    }
}
