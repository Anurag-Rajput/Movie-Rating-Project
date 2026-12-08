package com.javabrains.catalog.service;

import com.javabrains.catalog.model.MovieRatingMutationRequest;
import com.javabrains.catalog.model.ParticipantOperationStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
public class MovieInfoParticipantClient {
    private final RestClient restClient;

    public MovieInfoParticipantClient(RestClient restClient) {
        this.restClient = restClient;
    }

    public void validateMovie(String movieId) {
        restClient.get()
                .uri("http://movie-info-service/movies/{movieId}/exists", movieId)
                .retrieve()
                .toBodilessEntity();
    }

    public ParticipantOperationStatus getOperation(String sagaId) {
        return restClient.get()
                .uri("http://movie-info-service/rating-contributions/sagas/{sagaId}", sagaId)
                .retrieve()
                .body(ParticipantOperationStatus.class);
    }

    public ParticipantOperationStatus apply(String sagaId, String userId, String movieId, int rating) {
        return restClient.post()
                .uri("http://movie-info-service/movies/{movieId}/rating-contributions/sagas/{sagaId}",
                        movieId, sagaId)
                .body(new MovieRatingMutationRequest(userId, rating))
                .retrieve()
                .body(ParticipantOperationStatus.class);
    }

    public ParticipantOperationStatus compensate(String sagaId) {
        return restClient.post()
                .uri("http://movie-info-service/rating-contributions/sagas/{sagaId}/compensate", sagaId)
                .retrieve()
                .body(ParticipantOperationStatus.class);
    }
}
