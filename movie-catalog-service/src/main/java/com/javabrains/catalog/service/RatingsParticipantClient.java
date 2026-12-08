package com.javabrains.catalog.service;

import com.javabrains.catalog.model.ParticipantOperationStatus;
import com.javabrains.catalog.model.RatingMutationRequest;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
public class RatingsParticipantClient {
    private final RestClient restClient;

    public RatingsParticipantClient(RestClient restClient) {
        this.restClient = restClient;
    }

    public ParticipantOperationStatus getOperation(String sagaId) {
        return restClient.get()
                .uri("http://ratings-data-service/ratingsdata/sagas/{sagaId}", sagaId)
                .retrieve()
                .body(ParticipantOperationStatus.class);
    }

    public ParticipantOperationStatus apply(String sagaId, String userId, String movieId, int rating) {
        return restClient.post()
                .uri("http://ratings-data-service/ratingsdata/sagas/{sagaId}/users/{userId}/movies/{movieId}",
                        sagaId, userId, movieId)
                .body(new RatingMutationRequest(rating))
                .retrieve()
                .body(ParticipantOperationStatus.class);
    }

    public ParticipantOperationStatus compensate(String sagaId) {
        return restClient.post()
                .uri("http://ratings-data-service/ratingsdata/sagas/{sagaId}/compensate", sagaId)
                .retrieve()
                .body(ParticipantOperationStatus.class);
    }
}
