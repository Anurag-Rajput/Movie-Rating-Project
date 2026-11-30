package com.javabrains.ratings.controller;

import com.javabrains.ratings.model.RatingMutationRequest;
import com.javabrains.ratings.model.SagaOperationResult;
import com.javabrains.ratings.model.UserRatings;
import com.javabrains.ratings.service.RatingsDataService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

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

    @PostMapping("/ratingsdata/sagas/{sagaId}/users/{userId}/movies/{movieId}")
    public SagaOperationResult applyRating(@PathVariable String sagaId, @PathVariable String userId,
            @PathVariable String movieId, @RequestBody RatingMutationRequest request) {
        validateRating(request);
        return ratingsDataService.applyRating(sagaId, userId, movieId, request.getRating());
    }

    @GetMapping("/ratingsdata/sagas/{sagaId}")
    public SagaOperationResult getSagaOperation(@PathVariable String sagaId) {
        return ratingsDataService.getSagaOperation(sagaId);
    }

    @PostMapping("/ratingsdata/sagas/{sagaId}/compensate")
    public SagaOperationResult compensateRating(@PathVariable String sagaId) {
        return ratingsDataService.compensateRating(sagaId);
    }

    private void validateRating(RatingMutationRequest request) {
        if (request == null || request.getRating() < 1 || request.getRating() > 5) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Rating must be between 1 and 5");
        }
    }
}
