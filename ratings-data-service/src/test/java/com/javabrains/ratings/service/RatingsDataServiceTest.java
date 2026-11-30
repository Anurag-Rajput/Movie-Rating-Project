package com.javabrains.ratings.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.javabrains.ratings.model.SagaOperationResult;
import com.javabrains.ratings.repository.RatingsDataRepository;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;

class RatingsDataServiceTest {
    @Test
    void compensationRestoresPreviousRatingAndIsIdempotent() {
        JdbcTemplate jdbcTemplate = createDatabase("ratings-saga-test");
        jdbcTemplate.update(
                "INSERT INTO user_movie_ratings (user_id, movie_id, rating) VALUES (?, ?, ?)",
                "user-1", "550", 3);
        RatingsDataService service = new RatingsDataService(new RatingsDataRepository(jdbcTemplate));

        SagaOperationResult applied = service.applyRating("saga-1", "user-1", "550", 5);
        assertEquals("APPLIED", applied.getStatus());
        assertEquals(5, service.getRatings("user-1").getUserRatings().get(0).getRating());
        assertEquals("APPLIED", service.applyRating("saga-1", "user-1", "550", 5).getStatus());

        SagaOperationResult compensated = service.compensateRating("saga-1");

        assertEquals("COMPENSATED", compensated.getStatus());
        assertEquals(3, service.getRatings("user-1").getUserRatings().get(0).getRating());
        assertEquals("COMPENSATED", service.compensateRating("saga-1").getStatus());
    }

    private JdbcTemplate createDatabase(String name) {
        DriverManagerDataSource dataSource =
                new DriverManagerDataSource("jdbc:h2:mem:" + name + ";DB_CLOSE_DELAY=-1", "sa", "");
        dataSource.setDriverClassName("org.h2.Driver");
        new ResourceDatabasePopulator(new ClassPathResource("schema.sql")).execute(dataSource);
        return new JdbcTemplate(dataSource);
    }
}
