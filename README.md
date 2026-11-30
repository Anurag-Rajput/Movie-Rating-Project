# Spring Boot Microservices

A runnable, multi-module recreation of the Java Brains microservices series:

- **Level 1:** movie catalog, movie information, and ratings services; Eureka discovery and client-side load-balanced REST calls.
- **Level 2:** Resilience4j circuit breakers, retries, rate limiting, bulkheads, time limits, and explicit fallback responses.
- **Level 3:** Spring Cloud Config, `@Value` and typed `@ConfigurationProperties`, profile-specific configuration, and runtime refresh.

The sample uses Spring Boot 2.3.12 and Spring Cloud Hoxton for Eureka/Ribbon, with Resilience4j replacing the retired Hystrix library. The Spring Cloud Netflix components are end-of-life; use Java 8–15 for this older stack.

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
- `GET http://localhost:8081/configuration` — externally configured message.
- `POST http://localhost:8081/actuator/refresh` — reload refresh-scoped config from Config Server.
- `GET http://localhost:8082/movies/550` — movie details.
- `GET http://localhost:8083/ratingsdata/users/1` — ratings for a user.
- `http://localhost:8761` — Eureka dashboard.
- `http://localhost:8888/movie-catalog-service/default` — resolved catalog configuration.

To see refresh in action, change `catalog.message` in `config-repo/movie-catalog-service.properties`, restart the Config Server if needed, then refresh and read the value again:

```powershell
Invoke-RestMethod -Method Post -Uri "http://localhost:8081/actuator/refresh" -ContentType "application/json" -Body "{}"
Invoke-RestMethod "http://localhost:8081/configuration"
```

## Notes

`movie-catalog-service` owns the orchestration; each downstream service owns its data and REST API. Ratings are sample in-memory data. The catalog response wraps its list in an object rather than returning a bare JSON array. For production, put credentials in a secret store and do not commit them to the config repository.

The `movie-info-service` applies Resilience4j circuit breaker, retry, rate limiter, thread-pool bulkhead, and time limiter policies to its asynchronous movie lookup. The `movie-catalog-service` circuit breaker protects the aggregation endpoint and returns a degraded response on downstream failures.
