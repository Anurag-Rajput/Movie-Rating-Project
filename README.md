# Spring Boot Microservices

A runnable, multi-module recreation of the Java Brains microservices series:

- **Level 1:** movie catalog, movie information, and ratings services; Eureka discovery and client-side load-balanced REST calls.
- **Level 2:** Resilience4j circuit breakers, retries, rate limiting, bulkheads, time limits, and explicit fallback responses.
- **Level 3:** Spring Cloud Config, `@Value` and typed `@ConfigurationProperties`, profile-specific configuration, and runtime refresh.

The sample uses Java 17, Spring Boot 3.2, Spring Cloud 2023, Spring Data JPA, and Resilience4j. Catalog uses Spring's synchronous `RestClient` with Spring Cloud LoadBalancer for Eureka-discovered service calls.

## Run

Install Maven and a compatible JDK, then build from this directory:

```shell
mvn clean package
```

Start each application in a separate terminal, from the project root, in this order:

```shell
mvn -pl eureka-server spring-boot:run
mvn -pl config-server spring-boot:run
mvn -pl ratings-data-service spring-boot:run
mvn -pl movie-info-service spring-boot:run
mvn -pl movie-catalog-service spring-boot:run
```

The config server uses the checked-in `config-repo` directory as a native local backend by default, so the example starts without a Git URL or API key. To use the Git backend demonstrated in the course, set `CONFIG_REPO_URI` to a Git repository containing these property files, then start the config server with the `git` profile in PowerShell:

```powershell
$env:CONFIG_REPO_URI = "https://your-git-host/config-repo.git"
$env:SPRING_PROFILES_ACTIVE = "git"
mvn -pl config-server spring-boot:run
```

Set `MOVIEDB_API_KEY` to use live movie metadata; without it, the movie-info service uses local sample data. Service URLs and ports can be overridden with `CONFIG_SERVER_URI` and `EUREKA_SERVER_URI`.

## API

- `GET http://localhost:8081/catalog/1` — aggregated user catalog.
- `GET http://localhost:8081/catalog-resilient/1` — same catalog behind a Resilience4j circuit breaker.
- `POST http://localhost:8081/catalog/1/ratings` — submit or replace a movie rating through the orchestrated Saga.
- `GET http://localhost:8081/catalog/sagas/{sagaId}` — current Saga state and its audit events.
- `GET http://localhost:8081/configuration` — externally configured message.
- `POST http://localhost:8081/actuator/refresh` — reload refresh-scoped config from Config Server.
- `GET http://localhost:8082/movies/550` — movie details.
- `GET http://localhost:8083/ratingsdata/users/1` — ratings for a user.
- `POST http://localhost:8081/otp/request` and `POST http://localhost:8081/otp/verify` — development OTP flow backed by Redis.
- `http://localhost:8761` — Eureka dashboard.
- `http://localhost:8888/movie-catalog-service/default` — resolved catalog configuration.

To see refresh in action, change `catalog.message` in `config-repo/movie-catalog-service.properties`, restart the Config Server if needed, then refresh and read the value again:

```powershell
Invoke-RestMethod -Method Post -Uri "http://localhost:8081/actuator/refresh" -ContentType "application/json" -Body "{}"
Invoke-RestMethod "http://localhost:8081/configuration"
```

Submit a rating with an idempotency key (reuse the same key and body when retrying an unfinished Saga):

```powershell
Invoke-RestMethod -Method Post -Uri "http://localhost:8081/catalog/1/ratings" `
  -Headers @{ "Idempotency-Key" = "rating-saga-001" } `
  -ContentType "application/json" -Body '{"movieId":"550","rating":5}'
Invoke-RestMethod "http://localhost:8081/catalog/sagas/rating-saga-001"
```

The Catalog service coordinates the write: it validates the movie, saves the user's rating in Ratings Data, then updates that user's contribution to Movie Info's aggregate. If the second participant definitively did not apply its write, the Saga restores the previous Ratings Data value (or removes the new one). If a timeout makes a participant's outcome uncertain, the Saga remains retryable; replay the same request with the same `Idempotency-Key` after the service recovers. Participant operation records make retries and compensations idempotent, and prevent a compensation from overwriting a newer rating.

## Notes

`movie-catalog-service` owns the orchestration; each downstream service owns its data and REST API. Ratings and movie-rating contributions are stored in separate file-backed H2 databases under `./data` by default; override them with `RATINGS_DB_URL`, `MOVIE_INFO_DB_URL`, and `CATALOG_DB_URL`. The Catalog database stores Saga state and an append-only audit trail, which is not rolled back during compensation. The catalog response wraps its list in an object rather than returning a bare JSON array. For production, use a managed database and put credentials in a secret store.

The `movie-info-service` applies Resilience4j circuit breaker, retry, rate limiter, thread-pool bulkhead, and time limiter policies to its asynchronous movie lookup. The `movie-catalog-service` circuit breaker protects the aggregation endpoint and returns a degraded response on downstream failures. A Saga response with `COMPLETED` means both rating writes succeeded; `COMPENSATED` means the previous rating state was restored; `COMPENSATION_FAILED` requires inspection of the Saga audit and participant operation statuses.

The OTP endpoints use the existing Redis instance configured with `SPRING_DATA_REDIS_*`. OTPs are HMAC-hashed in Redis, expire after five minutes, are consumed once, and have request/verification limits. Console delivery is disabled by default; enable the `local` Spring profile for development only. Set a random `OTP_HASH_SECRET` of at least 32 bytes. Console delivery is not suitable for production; use a real delivery provider and authentication before exposing these endpoints publicly.
