package com.javabrains.catalog.service;

import com.javabrains.catalog.model.MovieRatingMutationRequest;
import com.javabrains.catalog.model.ParticipantOperationStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

@Service
public class MovieInfoParticipantClient {
    private final RestTemplate restTemplate;

    public MovieInfoParticipantClient(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    public void validateMovie(String movieId) {
        restTemplate.getForEntity(
                "http://movie-info-service/movies/{movieId}/exists", Void.class, movieId);
    }

    public ParticipantOperationStatus getOperation(String sagaId) {
        return restTemplate.getForObject(
                "http://movie-info-service/rating-contributions/sagas/{sagaId}",
                ParticipantOperationStatus.class, sagaId);
    }

    public ParticipantOperationStatus apply(String sagaId, String userId, String movieId, int rating) {
        return restTemplate.postForObject(
                "http://movie-info-service/movies/{movieId}/rating-contributions/sagas/{sagaId}",
                new MovieRatingMutationRequest(userId, rating), ParticipantOperationStatus.class, movieId, sagaId);
    }

    public ParticipantOperationStatus compensate(String sagaId) {
        return restTemplate.postForObject(
                "http://movie-info-service/rating-contributions/sagas/{sagaId}/compensate",
                null, ParticipantOperationStatus.class, sagaId);
    }
}
