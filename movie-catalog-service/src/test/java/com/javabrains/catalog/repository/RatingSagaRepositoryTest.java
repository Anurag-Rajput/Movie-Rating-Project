package com.javabrains.catalog.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.javabrains.catalog.model.RatingSagaRecord;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.web.server.ResponseStatusException;

@DataJpaTest(properties = {
        "spring.jpa.hibernate.ddl-auto=none",
        "spring.sql.init.mode=always",
        "spring.cloud.config.enabled=false"
})
@Import(RatingSagaRepository.class)
class RatingSagaRepositoryTest {
    @Autowired
    private RatingSagaRepository repository;

    @Test
    void persistsSagaStateAndRejectsReusedKeyWithDifferentRequest() {
        repository.createOrLoad("saga-1", "user-1", "550", 5);
        repository.transition("saga-1", "RATING_APPLIED", "RATINGS_DATA", "Saved");

        RatingSagaRecord existing = repository.createOrLoad("saga-1", "user-1", "550", 5);
        assertEquals("RATING_APPLIED", existing.getStatus());
        assertEquals(2, repository.findEvents("saga-1").size());
        assertThrows(ResponseStatusException.class,
                () -> repository.createOrLoad("saga-1", "user-1", "603", 4));
    }
}
