package com.javabrains.catalog.controller;

import com.javabrains.catalog.model.RatingSagaView;
import com.javabrains.catalog.model.RatingSubmissionRequest;
import com.javabrains.catalog.service.RatingSagaService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class RatingSagaController {
    private final RatingSagaService sagaService;

    public RatingSagaController(RatingSagaService sagaService) {
        this.sagaService = sagaService;
    }

    @PostMapping("/catalog/{userId}/ratings")
    public ResponseEntity<RatingSagaView> submitRating(@PathVariable String userId,
            @RequestHeader("Idempotency-Key") String sagaId,
            @RequestBody RatingSubmissionRequest request) {
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Rating request body is required");
        }
        RatingSagaView result = sagaService.submit(sagaId, userId, request.getMovieId(), request.getRating());
        if ("COMPLETED".equals(result.getStatus())) {
            return ResponseEntity.ok(result);
        }
        if ("COMPENSATED".equals(result.getStatus()) || "FAILED".equals(result.getStatus())) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(result);
        }
        return ResponseEntity.accepted().body(result);
    }

    @GetMapping("/catalog/sagas/{sagaId}")
    public RatingSagaView getSaga(@PathVariable String sagaId) {
        return sagaService.getSaga(sagaId);
    }
}
