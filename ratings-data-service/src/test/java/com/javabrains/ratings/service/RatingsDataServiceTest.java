package com.javabrains.ratings.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.javabrains.ratings.entity.UserMovieRatingEntity;
import com.javabrains.ratings.model.SagaOperationResult;
import com.javabrains.ratings.repository.RatingsDataRepository;
import com.javabrains.ratings.repository.UserMovieRatingJpaRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;

@DataJpaTest(properties = {
        "spring.jpa.hibernate.ddl-auto=none",
        "spring.sql.init.mode=always",
        "spring.cloud.config.enabled=false"
})
@Import(RatingsDataRepository.class)
class RatingsDataServiceTest {
    @Autowired
    private UserMovieRatingJpaRepository ratings;

    @Autowired
    private RatingsDataRepository repository;

    @Test
    void compensationRestoresPreviousRatingAndIsIdempotent() {
        ratings.save(new UserMovieRatingEntity("user-1", "550", 3, null));
        RatingsDataService service = new RatingsDataService(repository);

        SagaOperationResult applied = service.applyRating("saga-1", "user-1", "550", 5);
        assertEquals("APPLIED", applied.getStatus());
        assertEquals(5, service.getRatings("user-1").getUserRatings().get(0).getRating());
        assertEquals("APPLIED", service.applyRating("saga-1", "user-1", "550", 5).getStatus());

        SagaOperationResult compensated = service.compensateRating("saga-1");

        assertEquals("COMPENSATED", compensated.getStatus());
        assertEquals(3, service.getRatings("user-1").getUserRatings().get(0).getRating());
        assertEquals("COMPENSATED", service.compensateRating("saga-1").getStatus());
    }
}
