CREATE TABLE IF NOT EXISTS movie_rating_contributions (
    user_id VARCHAR(128) NOT NULL,
    movie_id VARCHAR(128) NOT NULL,
    rating INTEGER NOT NULL CHECK (rating BETWEEN 1 AND 5),
    last_saga_id VARCHAR(100),
    PRIMARY KEY (user_id, movie_id)
);

CREATE TABLE IF NOT EXISTS movie_rating_saga_operations (
    saga_id VARCHAR(100) PRIMARY KEY,
    user_id VARCHAR(128) NOT NULL,
    movie_id VARCHAR(128) NOT NULL,
    requested_rating INTEGER NOT NULL,
    previous_rating INTEGER,
    previous_rating_present BOOLEAN NOT NULL,
    previous_saga_id VARCHAR(100),
    status VARCHAR(32) NOT NULL
);

CREATE TABLE IF NOT EXISTS movie_rating_mutation_locks (
    user_id VARCHAR(128) NOT NULL,
    movie_id VARCHAR(128) NOT NULL,
    PRIMARY KEY (user_id, movie_id)
);
