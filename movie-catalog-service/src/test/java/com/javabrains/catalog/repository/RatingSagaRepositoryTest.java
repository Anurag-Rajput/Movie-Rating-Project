package com.javabrains.catalog.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.javabrains.catalog.model.RatingSagaRecord;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.web.server.ResponseStatusException;

class RatingSagaRepositoryTest {
    @Test
    void persistsSagaStateAndRejectsReusedKeyWithDifferentRequest() {
        DriverManagerDataSource dataSource =
                new DriverManagerDataSource("jdbc:h2:mem:catalog-saga-test;DB_CLOSE_DELAY=-1", "sa", "");
        dataSource.setDriverClassName("org.h2.Driver");
        new ResourceDatabasePopulator(new ClassPathResource("schema.sql")).execute(dataSource);
        RatingSagaRepository repository = new RatingSagaRepository(new JdbcTemplate(dataSource));

        repository.createOrLoad("saga-1", "user-1", "550", 5);
        repository.transition("saga-1", "RATING_APPLIED", "RATINGS_DATA", "Saved");

        RatingSagaRecord existing = repository.createOrLoad("saga-1", "user-1", "550", 5);
        assertEquals("RATING_APPLIED", existing.getStatus());
        assertEquals(2, repository.findEvents("saga-1").size());
        assertThrows(ResponseStatusException.class,
                () -> repository.createOrLoad("saga-1", "user-1", "603", 4));
    }
}
