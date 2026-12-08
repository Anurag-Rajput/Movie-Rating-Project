package com.javabrains.movieinfo.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.javabrains.movieinfo.entity.MovieRatingContributionEntity;
import com.javabrains.movieinfo.model.RatingSummary;
import com.javabrains.movieinfo.model.SagaOperationResult;
import com.javabrains.movieinfo.repository.MovieRatingContributionJpaRepository;
import com.javabrains.movieinfo.repository.MovieRatingRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;

@DataJpaTest(properties = {
        "spring.jpa.hibernate.ddl-auto=none",
        "spring.sql.init.mode=always",
        "spring.cloud.config.enabled=false"
})
@Import(MovieRatingRepository.class)
class MovieRatingServiceTest {
    @Autowired
    private MovieRatingContributionJpaRepository contributions;

    @Autowired
    private MovieRatingRepository repository;

    @Test
    void aggregateAverageRetainsFractionalRatings() {
        contributions.save(new MovieRatingContributionEntity("user-1", "550", 2, null));
        contributions.save(new MovieRatingContributionEntity("user-2", "550", 5, null));

        MovieRatingService service = new MovieRatingService(repository);
        assertEquals(3.5, service.getSummary("550").getAverageRating());
    }

    @Test
    void compensationRestoresContributionAndAggregate() {
        contributions.save(new MovieRatingContributionEntity("user-1", "550", 3, null));
        MovieRatingService service = new MovieRatingService(repository);

        SagaOperationResult applied = service.applyRating("saga-1", "user-1", "550", 5);
        assertEquals("APPLIED", applied.getStatus());
        RatingSummary updatedSummary = service.getSummary("550");
        assertEquals(5.0, updatedSummary.getAverageRating());
        assertEquals(1, updatedSummary.getRatingCount());

        SagaOperationResult compensated = service.compensateRating("saga-1");
        RatingSummary restoredSummary = service.getSummary("550");

        assertEquals("COMPENSATED", compensated.getStatus());
        assertEquals(3.0, restoredSummary.getAverageRating());
        assertEquals(1, restoredSummary.getRatingCount());
    }
}
