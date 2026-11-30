package com.javabrains.movieinfo.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.javabrains.movieinfo.model.RatingSummary;
import com.javabrains.movieinfo.model.SagaOperationResult;
import com.javabrains.movieinfo.repository.MovieRatingRepository;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;

class MovieRatingServiceTest {
    @Test
    void aggregateAverageRetainsFractionalRatings() {
        JdbcTemplate jdbcTemplate = createDatabase("movie-rating-average-test");
        jdbcTemplate.update(
                "INSERT INTO movie_rating_contributions (user_id, movie_id, rating) VALUES (?, ?, ?)",
                "user-1", "550", 2);
        jdbcTemplate.update(
                "INSERT INTO movie_rating_contributions (user_id, movie_id, rating) VALUES (?, ?, ?)",
                "user-2", "550", 5);
        MovieRatingService service = new MovieRatingService(new MovieRatingRepository(jdbcTemplate));

        assertEquals(3.5, service.getSummary("550").getAverageRating());
    }

    @Test
    void compensationRestoresContributionAndAggregate() {
        JdbcTemplate jdbcTemplate = createDatabase("movie-rating-saga-test");
        jdbcTemplate.update(
                "INSERT INTO movie_rating_contributions (user_id, movie_id, rating) VALUES (?, ?, ?)",
                "user-1", "550", 3);
        MovieRatingService service = new MovieRatingService(new MovieRatingRepository(jdbcTemplate));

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

    private JdbcTemplate createDatabase(String name) {
        DriverManagerDataSource dataSource =
                new DriverManagerDataSource("jdbc:h2:mem:" + name + ";DB_CLOSE_DELAY=-1", "sa", "");
        dataSource.setDriverClassName("org.h2.Driver");
        new ResourceDatabasePopulator(new ClassPathResource("schema.sql")).execute(dataSource);
        return new JdbcTemplate(dataSource);
    }
}
