package com.javabrains.catalog.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.javabrains.catalog.model.ParticipantOperationStatus;
import com.javabrains.catalog.model.RatingSagaRecord;
import com.javabrains.catalog.model.RatingSagaView;
import com.javabrains.catalog.repository.RatingSagaRepository;
import java.time.Instant;
import java.util.Collections;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.ResourceAccessException;

class RatingSagaServiceTest {
    private final RatingSagaRepository repository = org.mockito.Mockito.mock(RatingSagaRepository.class);
    private final RatingsParticipantClient ratingsClient =
            org.mockito.Mockito.mock(RatingsParticipantClient.class);
    private final MovieInfoParticipantClient movieInfoClient =
            org.mockito.Mockito.mock(MovieInfoParticipantClient.class);
    private final RatingSagaService service =
            new RatingSagaService(repository, ratingsClient, movieInfoClient);

    @Test
    void completesAfterBothParticipantsApplyTheRating() {
        when(repository.createOrLoad("saga-1", "user-1", "550", 5))
                .thenReturn(record("saga-1", "STARTED"));
        when(repository.findSaga("saga-1"))
                .thenReturn(record("saga-1", "RATING_APPLIED"), record("saga-1", "COMPLETED"));
        when(repository.findEvents("saga-1")).thenReturn(Collections.emptyList());
        when(ratingsClient.getOperation("saga-1")).thenReturn(operation("NOT_FOUND"));
        when(ratingsClient.apply("saga-1", "user-1", "550", 5))
                .thenReturn(operation("APPLIED", "saga-1"));
        when(movieInfoClient.getOperation("saga-1")).thenReturn(operation("NOT_FOUND"));
        when(movieInfoClient.apply("saga-1", "user-1", "550", 5))
                .thenReturn(operation("APPLIED", "saga-1"));

        RatingSagaView result = service.submit("saga-1", "user-1", "550", 5);

        assertEquals("COMPLETED", result.getStatus());
        verify(movieInfoClient).validateMovie("550");
        verify(repository).transition("saga-1", "MOVIE_INFO_PENDING", "MOVIE_INFO",
                "Applying movie rating contribution");
        verify(repository).transition("saga-1", "COMPLETED", "SAGA",
                "Both participant writes completed");
    }

    @Test
    void compensatesRatingsWhenMovieInfoRejectsTheWrite() {
        when(repository.createOrLoad("saga-2", "user-1", "550", 5))
                .thenReturn(record("saga-2", "STARTED"));
        when(repository.findSaga("saga-2"))
                .thenReturn(record("saga-2", "RATING_APPLIED"), record("saga-2", "COMPENSATING"),
                        record("saga-2", "COMPENSATED"));
        when(repository.findEvents("saga-2")).thenReturn(Collections.emptyList());
        when(ratingsClient.getOperation("saga-2"))
                .thenReturn(operation("NOT_FOUND"), operation("APPLIED"));
        when(ratingsClient.apply("saga-2", "user-1", "550", 5))
                .thenReturn(operation("APPLIED", "saga-2"));
        when(ratingsClient.compensate("saga-2")).thenReturn(operation("COMPENSATED"));
        when(movieInfoClient.getOperation("saga-2"))
                .thenReturn(operation("NOT_FOUND"), operation("NOT_FOUND"), operation("NOT_FOUND"));
        when(movieInfoClient.apply("saga-2", "user-1", "550", 5))
                .thenThrow(new ResourceAccessException("Movie Info unavailable"));

        RatingSagaView result = service.submit("saga-2", "user-1", "550", 5);

        assertEquals("COMPENSATED", result.getStatus());
        verify(movieInfoClient).validateMovie("550");
        verify(ratingsClient).compensate("saga-2");
        verify(repository).transition("saga-2", "COMPENSATED", "SAGA",
                "All applied writes were compensated");
    }

    private RatingSagaRecord record(String sagaId, String status) {
        Instant now = Instant.now();
        return new RatingSagaRecord(sagaId, "user-1", "550", 5, status, "", now, now);
    }

    private ParticipantOperationStatus operation(String status) {
        ParticipantOperationStatus operation = new ParticipantOperationStatus();
        operation.setStatus(status);
        return operation;
    }

    private ParticipantOperationStatus operation(String status, String sagaId) {
        ParticipantOperationStatus operation = operation(status);
        operation.setSagaId(sagaId);
        operation.setUserId("user-1");
        operation.setMovieId("550");
        operation.setRequestedRating(5);
        return operation;
    }
}
