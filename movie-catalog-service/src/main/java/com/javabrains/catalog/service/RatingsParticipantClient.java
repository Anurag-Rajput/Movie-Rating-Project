package com.javabrains.catalog.service;

import com.javabrains.catalog.model.ParticipantOperationStatus;
import com.javabrains.catalog.model.RatingMutationRequest;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

@Service
public class RatingsParticipantClient {
    private final RestTemplate restTemplate;

    public RatingsParticipantClient(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    public ParticipantOperationStatus getOperation(String sagaId) {
        return restTemplate.getForObject(
                "http://ratings-data-service/ratingsdata/sagas/{sagaId}",
                ParticipantOperationStatus.class, sagaId);
    }

    public ParticipantOperationStatus apply(String sagaId, String userId, String movieId, int rating) {
        return restTemplate.postForObject(
                "http://ratings-data-service/ratingsdata/sagas/{sagaId}/users/{userId}/movies/{movieId}",
                new RatingMutationRequest(rating), ParticipantOperationStatus.class, sagaId, userId, movieId);
    }

    public ParticipantOperationStatus compensate(String sagaId) {
        return restTemplate.postForObject(
                "http://ratings-data-service/ratingsdata/sagas/{sagaId}/compensate",
                null, ParticipantOperationStatus.class, sagaId);
    }
}
