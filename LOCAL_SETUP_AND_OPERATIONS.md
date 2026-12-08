# Local Setup and Operations Guide

This guide explains how to run the six applications locally, what each operation does, which microservice concepts it demonstrates, and how to discuss those concepts in an interview.

## 1. What is in this project?

The project has six independently runnable Spring Boot applications:

| Module | Default port | Responsibility |
| --- | ---: | --- |
| `eureka-server` | 8761 | Service registry. Applications register here and discover other services by logical service name. |
| `config-server` | 8888 | Serves externalized application properties from the local `config-repo` directory. |
| `ratings-data-service` | 8083 | Owns users' movie ratings and the rating participant's Saga operation records. |
| `movie-info-service` | 8082 | Supplies movie details, owns per-user movie rating contributions, and returns aggregate rating summaries. |
| `movie-catalog-service` | 8081 | Aggregates the catalog read and orchestrates the distributed rating Saga. |
| `api-gateway` | 8080 | Client-facing Spring Cloud Gateway; routes requests to application services through Eureka. |

Clients call the API Gateway, which routes requests to the services through Eureka-discovered service names. Catalog also calls the participant services directly through Eureka. The service ports remain available for local troubleshooting. Eureka and Config Server are infrastructure services, not Saga participants.

The root `pom.xml` is a Maven parent/aggregator: it lists the six modules, centralizes compatible dependency versions, and configures Java compilation. `mvn clean package` builds the child applications; the root project itself is not a runtime service.

### Main request paths

```text
Browser / API client
       |
       +----> API Gateway (8080)
                    |
                    +----> Movie Catalog (8081)
                    |             \
                    |              \----> Ratings Data (8083)
                    |                     user rating + operation record
                    |
                    +--------------------> Movie Info (8082)
                                          movie details + contribution + aggregate

All four application services register with Eureka (8761).
The applications load external properties from Config Server (8888).
```

For a rating write, Catalog is the Saga orchestrator. Ratings Data and Movie Info are the two business participants. Each participant writes only to its own database. The operation is therefore not one ACID transaction spanning three services.

## 2. Prerequisites

- JDK 17 or newer. The project compiles for Java 17.
- Maven installed and available as `mvn` in PowerShell.
- A terminal opened in the repository root, the directory containing the root `pom.xml`.

Check the installed tools:

```powershell
java -version
mvn -version
```

The project uses Spring Boot 3.2, Spring Cloud 2023, Spring Data JPA, and Resilience4j 2.2.0. Catalog makes synchronous downstream calls with Spring `RestClient` and Spring Cloud LoadBalancer.

## 3. Build the project

From the project root:

```powershell
mvn clean package
```

This cleans and packages all modules declared in the root POM. `clean` removes Maven build output, and `package` compiles the applications, runs their tests, and creates their artifacts. The Spring Boot modules use the Boot Maven plugin to repackage executable application JARs.

To build a module and required Maven modules:

```powershell
mvn -pl movie-catalog-service -am package
```

`-pl` selects a project and `-am` also builds its required projects. This project’s services are separate runnable applications even though Maven builds them as one multi-module project.

## 4. Start all services locally

Open six PowerShell terminals, each with its working directory set to the project root. Keep each terminal open while using the service. Start them in this order:

**Terminal 1 — Eureka**

```powershell
mvn -pl eureka-server spring-boot:run
```

Eureka starts at `http://localhost:8761`. It allows services to register and discover one another without hard-coding participant hostnames in Catalog.

**Terminal 2 — Config Server**

```powershell
mvn -pl config-server spring-boot:run
```

The default `native` profile serves checked-in files from `config-repo`; a remote Git repository is not required for local development.

**Terminal 3 — Ratings Data**

```powershell
mvn -pl ratings-data-service spring-boot:run
```

**Terminal 4 — Movie Info**

```powershell
mvn -pl movie-info-service spring-boot:run
```

**Terminal 5 — Movie Catalog**

```powershell
mvn -pl movie-catalog-service spring-boot:run
```

**Terminal 6 — API Gateway**

```powershell
mvn -pl api-gateway spring-boot:run
```

The Gateway registers with Eureka and listens on `http://localhost:8080`. It routes `/catalog/**`, `/catalog-resilient/**`, `/configuration`, and `/otp/**` to Catalog; `/movies/**` and `/rating-contributions/**` to Movie Info; and `/ratingsdata/**` to Ratings Data. The Gateway does not expose downstream actuator endpoints; use service ports for direct health checks and Catalog's `/actuator/refresh`.

Config Server and Eureka should be available before starting the application services. Those services register with Eureka and use Config Server for external configuration. When they are up, open `http://localhost:8761` and check that `MOVIE-CATALOG-SERVICE`, `MOVIE-INFO-SERVICE`, and `RATINGS-DATA-SERVICE` appear in the registry.

### Configuration and local data

- Service ports and local defaults are in each module's `src/main/resources/application.properties`.
- Shared/external properties are in `config-repo`.
- The Config Server listens on port 8888 and serves the native local backend by default.
- Each business service has a separate file-backed H2 database by default: `./data/movie-catalog`, `./data/movie-info`, and `./data/ratings-data`. Relative paths are resolved from each application's working directory. Keep these databases between runs if you want to retain Saga and rating state.
- Override the database JDBC URLs with `CATALOG_DB_URL`, `MOVIE_INFO_DB_URL`, and `RATINGS_DB_URL`. Database credentials can be set with the corresponding `*_DB_USER` and `*_DB_PASSWORD` environment variables.
- Without `MOVIEDB_API_KEY`, Movie Info uses local sample movie records. Saga movie validation succeeds for sample IDs `550`, `603`, `13`, and `155`. Configure `MOVIEDB_API_KEY` to validate and retrieve movie details from The Movie Database (TMDB).
- `CONFIG_SERVER_URI` and `EUREKA_SERVER_URI` override the default Config Server and Eureka URLs.
- The Catalog OTP demo requires an existing Redis instance. Configure it with Spring Boot's `SPRING_DATA_REDIS_HOST`, `SPRING_DATA_REDIS_PORT`, and optional `SPRING_DATA_REDIS_PASSWORD` environment variables.
- Distributed tracing is enabled for the Gateway and business services. The default OTLP endpoint is `http://localhost:4318/v1/traces`, and the default local sampling probability is 100%; override with `OTEL_EXPORTER_OTLP_TRACES_ENDPOINT` and `TRACING_SAMPLING_PROBABILITY`.

PowerShell environment variables apply to processes started from that same terminal. For example:

```powershell
$env:MOVIEDB_API_KEY = "your-tmdb-api-key"
mvn -pl movie-info-service spring-boot:run
```

Do not commit API keys or database credentials to source control.

### OpenTelemetry traces

Download and extract the Jaeger Windows AMD64 archive from the [Jaeger v1.62.0 release](https://github.com/jaegertracing/jaeger/releases/tag/v1.62.0). In a terminal opened in the extracted folder, run:

```text
jaeger-all-in-one.exe
```

Jaeger receives OTLP/HTTP directly on port 4318 and serves its UI at `http://localhost:16686`. No container runtime or separate OpenTelemetry Collector is needed. With Jaeger running, call an endpoint such as `http://localhost:8080/catalog/1`, then select a service in Jaeger and search for the trace. Stop Jaeger with `Ctrl+C`.

Sampling defaults to 100% for this local demo. Set a lower `TRACING_SAMPLING_PROBABILITY` for production traffic. Avoid adding OTPs, credentials, or other sensitive values to logs or span attributes.

### Check service health and configuration

```powershell
Invoke-RestMethod "http://localhost:8081/actuator/health"
Invoke-RestMethod "http://localhost:8082/actuator/health"
Invoke-RestMethod "http://localhost:8083/actuator/health"
Invoke-RestMethod "http://localhost:8080/actuator/health"
Invoke-RestMethod "http://localhost:8888/movie-catalog-service/default"
```

The first three calls use Spring Boot Actuator's health endpoint. The last asks Config Server for the resolved default Catalog configuration. A service can have a healthy process but still be unable to reach a dependency, so also try the end-to-end catalog and Saga operations below.

## 5. Perform the application operations

The examples use PowerShell's `Invoke-RestMethod`. Use the Gateway at port 8080 as the normal entry point for client operations; participant mutation endpoints are documented separately for understanding and controlled troubleshooting.

### 5.1 Read a user's movie catalog

```powershell
Invoke-RestMethod "http://localhost:8080/catalog/1"
```

Catalog asks Ratings Data for user `1`'s ratings, then asks Movie Info for each movie's details and aggregate rating summary. It returns a catalog response containing the combined data. This is a synchronous service-composition/read-aggregation flow, not a Saga and not a distributed write transaction. The exact data depends on the local sample records and persisted H2 state.

**Concepts:** service-to-service REST calls, Eureka service discovery, data ownership, and API composition. The caller sees one response assembled from data owned by multiple services.

**Interview questions**

- **Why does Catalog combine the responses instead of joining the services' databases?** Each service owns its data and exposes behavior through its API. A cross-service database join couples deployments and bypasses ownership boundaries.
- **What trade-off does this aggregation introduce?** The response depends on downstream availability and latency. It also creates a chatty-call/latency concern if each rating requires a separate movie lookup.
- **Is this the same as a database join?** No. It is an application-level composition of network responses, with independent service failures and network latency.

### 5.2 Read through the resilient Catalog endpoint

```powershell
Invoke-RestMethod "http://localhost:8080/catalog-resilient/1"
```

This returns the same kind of catalog through the Catalog circuit-breaker-protected path. If downstream calls fail repeatedly, the circuit breaker can open and the service can return its configured degraded/fallback response rather than continuing to issue calls that are likely to fail.

The Catalog circuit breaker is configured with a sliding window of 10 calls, a minimum of 5 calls before evaluating the failure rate, a 50% failure threshold, and a 5-second open-state wait.

**Concepts:** a circuit breaker prevents repeated calls to an unhealthy dependency. Its states are commonly described as closed (calls pass and outcomes are measured), open (calls fail fast), and half-open (limited trial calls determine whether recovery succeeded).

**Interview questions**

- **How is a circuit breaker different from retry?** Retry repeats an operation; a circuit breaker stops calls temporarily when failures indicate a dependency is unhealthy. Blind retries can add load during an outage.
- **What does a fallback mean?** A predefined degraded response used when the protected operation cannot return its normal response. It should be explicit and should not pretend that a business write succeeded.
- **Why is the minimum call count useful?** It avoids opening the breaker based on too few samples.

### 5.3 Get movie details and its rating aggregate

```powershell
Invoke-RestMethod "http://localhost:8080/movies/550"
```

Movie Info retrieves movie metadata and adds the current average rating and rating count from its local contribution data. With no TMDB key, known sample IDs use local records. The Saga validation endpoint uses a stricter check: an unknown ID is rejected before the Saga applies business writes.

**Concepts:** an independently owned read model and a derived aggregate. Movie Info owns the movie-rating contributions and computes the aggregate; it does not need to query Ratings Data for every rating to calculate it.

**Interview questions**

- **Why does Movie Info own the aggregate?** It owns the contribution records used to compute that aggregate, so its result is locally consistent with its own data.
- **What does an average and count tell a client?** The average is the arithmetic mean of recorded contributions; the count is how many contribution rows are included. They are distinct from a single user's rating.

### 5.4 Read ratings for a user

```powershell
Invoke-RestMethod "http://localhost:8080/ratingsdata/users/1"
```

This reads the Ratings Data service's user-rating view. It is useful for checking the rating participant's result after a Saga. The response is owned by Ratings Data; Catalog normally reads it on behalf of the application client when building the catalog.

**Concepts:** service-owned data and an API boundary. Call this endpoint to inspect the Ratings Data view, not to infer that Movie Info's contribution has also been updated.

### 5.5 Submit or replace a rating through the Saga

Run this from PowerShell:

```powershell
$headers = @{ "Idempotency-Key" = "rating-saga-001" }
$body = @{ movieId = "550"; rating = 5 } | ConvertTo-Json

Invoke-RestMethod -Method Post `
  -Uri "http://localhost:8080/catalog/1/ratings" `
  -Headers $headers `
  -ContentType "application/json" `
  -Body $body
```

Replace `1` with the user ID, `550` with a known movie ID, and `5` with an integer from 1 through 5. Use a unique `Idempotency-Key` for each logically new rating submission. When retrying this same operation, use the same key and the same user/movie/rating values.

The Catalog orchestrator performs this sequence:

1. Validate the key, user ID, movie ID, and rating; create or load a durable Saga record.
2. Ask Movie Info to validate that the movie exists. An invalid movie fails before either business participant is written.
3. Check Ratings Data's operation record for this Saga ID. If it has not been applied, write the user's rating and record the prior value needed for compensation.
4. Check Movie Info's operation record. If it has not been applied, write or replace that user's movie contribution and record its prior value.
5. Mark the Saga complete only after both participants confirm the matching write. Movie Info's aggregate average/count then reflects the contribution.

For an existing user/movie rating, this operation replaces that user's old rating; it does not add a second rating for the same user/movie. The participant services make their operations idempotent by recording the Saga ID and payload. The Catalog database separately stores the orchestrator's Saga state and append-only audit events.

This is an **orchestrated Saga**: one service coordinates a sequence of local transactions. It is not a distributed ACID transaction; successful earlier local writes are undone with compensating business operations if a later participant definitively fails.

**Concepts:** orchestration, local transactions, compensating actions, eventual consistency, idempotency, durable workflow state, and auditability. The operation may temporarily be incomplete while services recover.

**Interview questions**

- **Why is this a Saga instead of a distributed transaction?** Each service commits its own database transaction. The workflow uses forward steps and compensating operations rather than a single transaction manager locking multiple databases.
- **What is orchestration?** A coordinator directs the participants, tracks progress, decides the next step, and initiates compensation when needed. The alternative choreography has participants react to events without one central workflow coordinator.
- **What does a compensation do?** It performs a new business write that semantically reverses an earlier write, such as restoring the old rating or removing a newly created one. It is not a database rollback across services.
- **Why is the request idempotency key necessary?** A caller may not know whether a timed-out request committed. Reusing the key lets the coordinator find the original Saga and reconcile participant operation records instead of starting a duplicate workflow.
- **What if the key is reused with a different payload?** A Saga ID identifies one logical operation. Use a new key for a new rating; retries with the old key must retain the original payload.
- **Why validate the movie before writing ratings?** It prevents unnecessary writes and compensation for a request that could be rejected up front.
- **Can a Saga provide immediate global consistency?** No. It provides eventual consistency: while steps are running or recovering, participants may temporarily reflect different states.

### 5.6 Inspect Saga status and audit events

```powershell
Invoke-RestMethod "http://localhost:8080/catalog/sagas/rating-saga-001"
```

Use the exact key sent in `Idempotency-Key`. The response contains the Saga's current state and its ordered audit events. This is the primary way to learn which participant step succeeded, failed, or needs recovery.

Relevant states include:

| State | Meaning |
| --- | --- |
| `STARTED` | Saga record exists; forward work is beginning. |
| `MOVIE_VALIDATED` | Movie Info confirmed the movie before the business writes. |
| `RATING_APPLIED` | Ratings Data recorded the user's rating. |
| `MOVIE_INFO_PENDING` | The contribution write is in progress or awaiting reconciliation. |
| `MOVIE_RATING_APPLIED` | Movie Info recorded the contribution. |
| `COMPLETED` | Both participant writes were confirmed. |
| `COMPENSATING` | The coordinator is reversing applied steps. |
| `COMPENSATED` | All applied writes were compensated. |
| `COMPENSATION_FAILED` | Compensation could not safely finish; inspect the audit and participant states. |
| `FAILED` | A definitive failure occurred before the Saga could complete. |

The submission endpoint returns HTTP 200 for `COMPLETED`, HTTP 409 for `COMPENSATED` or `FAILED`, and HTTP 202 for nonterminal/recovery states. HTTP 202 means the Saga is not complete yet; it is not a success confirmation. A missing Saga ID returns 404.

If a network timeout makes a participant's outcome uncertain, the Catalog audit records recovery-needed information instead of guessing that the write failed. Once the service is available, resubmit the same request with the same key and payload. The coordinator checks participant status and continues or compensates based on the durable records.

**Concepts:** a durable state machine, append-only audit log, recovery after uncertain network outcomes, and the difference between HTTP acceptance and business completion.

**Interview questions**

- **Why persist Saga state?** A process can restart between steps. Durable state allows the coordinator to inspect progress and resume rather than losing in-memory workflow context.
- **Why keep audit events after compensation?** Compensation changes business state but should not erase the history of what happened. The audit trail supports troubleshooting and operational recovery.
- **What does HTTP 202 mean here?** Processing is not yet complete; use the Saga status endpoint and replay the idempotent request when recovery is needed.
- **How does the implementation handle a timeout after a participant write?** It queries the participant's operation status. If it cannot establish the outcome, it records a recovery-needed state and waits for replay rather than assuming success or failure.

### 5.7 Request and verify a development OTP

The OTP endpoints use the existing Redis instance. Console delivery is enabled only with the `local` profile; the default profile refuses OTP requests. Stop the normal Catalog process, then start it from PowerShell with a secret and Redis connection:

```powershell
$secretBytes = New-Object byte[] 32
[System.Security.Cryptography.RandomNumberGenerator]::Fill($secretBytes)
$env:OTP_HASH_SECRET = [Convert]::ToBase64String($secretBytes)
$env:SPRING_PROFILES_ACTIVE = "local"
$env:SPRING_DATA_REDIS_HOST = "localhost"
$env:SPRING_DATA_REDIS_PORT = "6379"
mvn -pl movie-catalog-service spring-boot:run
```

Request a code. The response does not contain the OTP; copy it from the Catalog terminal's development log:

```powershell
Invoke-RestMethod -Method Post -Uri "http://localhost:8080/otp/request" `
  -ContentType "application/json" -Body '{"subjectId":"user-123","purpose":"LOGIN"}'
```

Verify it with the same subject and purpose:

```powershell
$code = Read-Host "OTP from the Catalog log"
$body = @{ subjectId = "user-123"; purpose = "LOGIN"; code = $code } | ConvertTo-Json
Invoke-RestMethod -Method Post -Uri "http://localhost:8080/otp/verify" `
  -ContentType "application/json" -Body $body
```

Codes are HMAC-hashed in Redis, expire after five minutes, and are consumed on successful verification. Verification is limited to five attempts; issuance is limited per subject and client address. `OTP_HASH_SECRET` must be at least 32 bytes and must be shared across Catalog instances. Console delivery is for local development only—not production. A real delivery provider and authentication are required before exposing OTP endpoints publicly.

## 6. Participant Saga APIs

These are internal participant endpoints used by Catalog. Normally submit a rating through Catalog rather than calling these mutation routes directly. Direct participant writes bypass orchestration and can leave Ratings Data and Movie Info inconsistent.

### Ratings Data participant

```text
POST /ratingsdata/sagas/{sagaId}/users/{userId}/movies/{movieId}
GET  /ratingsdata/sagas/{sagaId}
POST /ratingsdata/sagas/{sagaId}/compensate
```

The apply request body is `{"rating":5}`. The apply operation stores the requested rating and the prior value. The status route lets the coordinator reconcile an uncertain request. Compensation restores the previous value or removes the newly created value.

### Movie Info participant

```text
GET  /movies/{movieId}/exists
POST /movies/{movieId}/rating-contributions/sagas/{sagaId}
GET  /rating-contributions/sagas/{sagaId}
POST /rating-contributions/sagas/{sagaId}/compensate
```

The existence route returns HTTP 204 when the movie is recognized. The apply request body is `{"userId":"1","rating":5}`. The status route supports replay/reconciliation; compensation restores or removes the contribution.

Participant operation records distinguish `NOT_FOUND`, `APPLIED`, `COMPENSATED`, and `CONFLICT` outcomes. A compensation will not overwrite a later operation. If a newer write conflicts with compensation, the coordinator records `COMPENSATION_FAILED` so it can be inspected and resolved instead of silently clobbering newer data.

**Interview questions**

- **Why does each participant have an operation-status endpoint?** After a timeout, the caller cannot tell from the missing response whether the remote transaction committed. A status query resolves that ambiguity using participant-owned durable state.
- **Why can compensation report a conflict?** Reverting an old Saga over a newer rating would lose valid data. Detecting the conflict is safer than overwriting the newer operation.
- **Why are participant APIs not the public entry point?** They represent workflow steps. The coordinator enforces validation, ordering, state tracking, and compensation around them.

## 7. Resilience4j and runtime configuration

### Movie Info lookup resilience

`GET /movies/{movieId}` applies the configured Resilience4j policies to asynchronous movie lookups:

- **Circuit breaker:** stops sending calls when the configured failure threshold is reached; the sample uses a 10-call window, at least 5 calls before evaluation, a 50% threshold, and a 5-second open period.
- **Retry:** retries a failed lookup up to 3 attempts with a 250 ms wait.
- **Rate limiter:** permits 10 calls per 1-second period; excess calls do not wait because `timeoutDuration=0`.
- **Thread-pool bulkhead:** isolates asynchronous work with a core pool of 2 threads, maximum of 5 threads, and queue capacity of 10. This bounds concurrent work and queued tasks.
- **Time limiter:** limits the asynchronous operation to 3 seconds and requests cancellation of its running future after timeout.
- **Fallback:** returns sample metadata when available, otherwise a generic temporarily-unavailable movie description; it includes the current rating summary.

The policies protect the metadata lookup endpoint. Saga validation uses Movie Info's explicit validation path so an invalid movie does not get treated as successful merely because a metadata fallback exists.

**Interview questions**

- **What is a bulkhead?** A concurrency isolation boundary that limits how much work one dependency can consume, reducing the chance it exhausts all application threads/resources.
- **What is the difference between a rate limiter and a bulkhead?** A rate limiter limits calls over time; a bulkhead limits simultaneous in-flight work or queued work.
- **Why can retries be harmful?** They multiply traffic during dependency failures. Retries should be bounded and used with timeouts/circuit breakers, and write retries require idempotency.
- **When is a time limiter useful?** When an asynchronous operation must have a bounded wait. It does not guarantee that a remote side effect was cancelled or rolled back.
- **Can these policies be applied indiscriminately to Saga writes?** No. A retry of a write must be idempotent and reconcile the result to avoid duplicate or inconsistent effects.

### Externalized Config Server properties

The local Config Server serves `config-repo` in its native profile. The Catalog's message is defined in `config-repo/movie-catalog-service.properties` and can be read with:

```powershell
Invoke-RestMethod "http://localhost:8080/configuration"
```

To demonstrate refresh, change `catalog.message` in the relevant file in `config-repo`, then ask the running Catalog service to refresh:

```powershell
Invoke-RestMethod -Method Post `
  -Uri "http://localhost:8081/actuator/refresh" `
  -ContentType "application/json" `
  -Body "{}"

Invoke-RestMethod "http://localhost:8080/configuration"
```

The `/configuration` endpoint reports the current message and active Spring profiles. `@RefreshScope` allows the refresh-scoped bean to be recreated with the updated value. This is runtime configuration refresh, not a redeployment and not a refresh of every arbitrary application property.

To use the optional Git backend instead of the native local backend, configure `CONFIG_REPO_URI` and start Config Server with the `git` profile:

```powershell
$env:CONFIG_REPO_URI = "https://your-git-host/config-repo.git"
$env:SPRING_PROFILES_ACTIVE = "git"
mvn -pl config-server spring-boot:run
```

Use a private repository and appropriate credential management for non-public configuration. Do not put secrets in a checked-in properties file.

**Concepts:** centralized externalized configuration, environment-specific Spring profiles, and refresh-scoped beans.

**Interview questions**

- **Why use Config Server?** It centralizes application configuration and separates environment settings from application binaries.
- **Does every property update automatically take effect?** No. Refresh behavior depends on Spring Cloud refresh support and the beans/properties involved. In this example, the message endpoint uses `@RefreshScope`.
- **Why have profiles?** Profiles select environment-specific configuration, such as `native` for a local file backend or `git` for a remote repository.

## 8. Suggested end-to-end practice sequence

1. Start Eureka, Config Server, Ratings Data, Movie Info, Catalog, and API Gateway in separate terminals.
2. Confirm the four application services appear in Eureka.
3. Read `GET /catalog/1` and `GET /movies/550`.
4. Submit a rating with a new idempotency key.
5. Read the Saga status and event history, then query the user's Ratings Data and Movie Info aggregate.
6. Submit the exact same request again with the same key to observe idempotent replay.
7. Submit a different rating using a new key to observe an update and aggregate recalculation.
8. Read `/catalog-resilient/1` and `/configuration`.
9. Change the Catalog message, call the refresh endpoint, and read `/configuration` again.
10. Review the Saga state and event history for each write rather than relying only on the POST response.

## 9. Troubleshooting

| Symptom | Checks |
| --- | --- |
| A service does not start | Confirm JDK/Maven versions, check whether its port is already in use, and read the startup error in that service's terminal. |
| Applications cannot find one another | Start Eureka first, confirm services register at `http://localhost:8761`, and check `EUREKA_SERVER_URI`. |
| Config Server is unavailable or properties are missing | Start Config Server before the clients; check port 8888 and the active Config Server profile. The default local backend is `native`. |
| Saga returns HTTP 202 | Read `GET /catalog/sagas/{same-key}`. It indicates unresolved/in-progress work, not confirmed completion. After dependencies recover, retry with the exact same key and body. |
| Saga is `COMPENSATION_FAILED` | Inspect its audit events and participant operation statuses. Compensation may be unresolved or may have detected a newer write that it must not overwrite. |
| Movie validation returns 404 | Without `MOVIEDB_API_KEY`, use one of the local sample movie IDs: `550`, `603`, `13`, or `155`. |
| A prior run's data appears | The H2 databases are file-backed and persist across starts. Use a new idempotency key for a new Saga; do not reuse an old key for a different payload. |

## 10. Interview recap

Be ready to draw the write sequence and explain that Catalog orchestrates local transactions rather than opening a single distributed transaction. Explain why the Saga key is stable across retries, why participants store their own operation status and previous values, and why compensation is a new guarded business operation rather than a rollback. Be able to distinguish the Saga's eventual consistency and audit trail from the synchronous catalog read aggregation, and distinguish Resilience4j's circuit breaker, retry, rate limiter, bulkhead, and time limiter. Finally, explain the API Gateway as the client-facing routing layer, Eureka as service discovery, and Config Server as externalized configuration; none is a Saga participant.
