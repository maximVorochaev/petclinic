# Petclinic Microservices

A learning-oriented microservice system built on **Spring Boot 4.0.1 / Java 17**. It shows, end to end, how to combine:

- **Event-driven integration** with Apache Kafka (transactional outbox, projections, async commands, retries, dead-letter topics, idempotent consumers, batch consumers);
- **Centralised identity** with Keycloak (OAuth 2.0 / OIDC: JWT resource servers, role mapping, machine-to-machine client credentials);
- **Database-per-service** persistence with PostgreSQL and Flyway migrations;
- **Docker Compose** based infrastructure that can be started piece by piece or all at once.

> Documentation language: English. `infrastructure/README.md` (Russian) is a short note on why the compose files are split.

---

## Table of contents

1. [Architecture at a glance](#1-architecture-at-a-glance)
2. [Repository layout](#2-repository-layout)
3. [Technology stack](#3-technology-stack)
4. [Services](#4-services)
5. [Kafka in detail](#5-kafka-in-detail)
6. [Keycloak and security in detail](#6-keycloak-and-security-in-detail)
7. [Database and migrations](#7-database-and-migrations)
8. [Infrastructure and Docker Compose](#8-infrastructure-and-docker-compose)
9. [Spring profiles and configuration](#9-spring-profiles-and-configuration)
10. [How to build, run and try it](#10-how-to-build-run-and-try-it)
11. [Testing](#11-testing)
12. [Nuances, gotchas and known limitations](#12-nuances-gotchas-and-known-limitations)
13. [Troubleshooting](#13-troubleshooting)

---

## 1. Architecture at a glance

```
                          ┌──────────────────────────┐
   browser / Postman ───► │        Keycloak          │  realm: petclinic  (port 8180)
   (auth code + PKCE)     │  users, roles, clients   │
                          └───────────┬──────────────┘
                                      │ JWT (RS256, realm_access.roles)
              ┌───────────────────────┴───────────────────────┐
              ▼                                               ▼
   ┌─────────────────────┐   events (Kafka)       ┌─────────────────────────┐
   │   petclinic-vet     │ ─────────────────────► │    petclinic-visit      │
   │   :8081             │  petclinic.vet.events  │    :8082                │
   │  owns Vets          │  (outbox → Kafka)      │  owns Visits            │
   │  DB: petclinic-vet  │                        │  DB: petclinic-visit    │
   └─────────────────────┘                        │  local vet projection   │
                                                  └───────────┬─────────────┘
                                                              │  commands + events
                                                              ▼
                                      petclinic.visit.commands  ──► visit-booking-processor
                                      petclinic.visit.events    ──► notification-service (batch)
                                                                ──► analytics-service    (batch)
```

Key ideas:

| Idea | Where it is implemented |
|---|---|
| Each service owns its database | `petclinic-vet` / `petclinic-visit` DBs on one Postgres instance |
| Services never call each other synchronously for the booking flow | Visit keeps a **local projection** of vets (`vet_view`) fed by Kafka |
| No dual-write on the vet side | **Transactional outbox** (`integration_outbox`) + scheduled relay |
| At-least-once delivery made safe | **Idempotent consumers** (`processed_kafka_message`) |
| Booking is asynchronous | `POST /api/v1/visits` → `202 Accepted` + a request id to poll |
| Per-vet ordering | Kafka record key = `vetId` for commands |
| Authentication/authorisation | Keycloak JWT; roles mapped to `ROLE_*` authorities |
| Service-to-service auth | OAuth2 **client credentials** (`visit-service` client) |

---

## 2. Repository layout

```
petclinic/
├── pom.xml                         # root aggregator + Spring Boot parent, MapStruct/Lombok wiring
├── libraries/
│   └── common-core/                # shared library (Kafka contracts, JWT converter, ErrorResponse)
├── services/
│   ├── pom.xml                     # aggregator; declares common-core for every service
│   ├── petclinic-vet/              # Vet CRUD service + outbox producer          (port 8081)
│   └── petclinic-visit/            # Visit booking, Kafka consumers/producers    (port 8082)
├── infrastructure/
│   ├── kafka/                      # Kafka + ZooKeeper + topic bootstrap (topics.sh)
│   ├── keycloak/                   # Keycloak + its Postgres + realm-export.json
│   ├── redis/                      # Redis (not wired into services yet)
│   ├── monitoring/                 # Prometheus config placeholder
│   ├── docker/base/                # base image notes
│   └── compose/                    # aggregating compose files (app, kafka overrides, full, monitoring)
├── .tasks/                         # original task descriptions (Kafka assignment)
├── .claude/                        # Claude Code agents / skills / settings for this repo
├── CLAUDE.md                       # guidance for Claude Code
└── notes.txt                       # personal scratch notes (docker commands, OAuth notes)
```

Stray artifacts that are **not** modules: a top-level `petclinic-vet/` folder (only an `.iml`) and `libraries/src` (a leftover `App.java`).

### `libraries/common-core`

The only shared code. Services depend on it (version `1.0.0-SNAPSHOT`) and **it must be installed in the local Maven repo first**.

| Class | Purpose |
|---|---|
| `kafka.KafkaMessage` | The versioned message **envelope** used for every command/event |
| `kafka.KafkaTopics` | Topic name constants (+ `.dlt` variants) |
| `kafka.KafkaMessageTypes` | Logical message types (`vet.created`, `visit.schedule`, …) |
| `kafka.VetEventPayload` | Payload of vet lifecycle events |
| `kafka.VisitScheduleCommandPayload` | Payload of the `visit.schedule` command |
| `kafka.VisitEventPayload` | Payload of visit result events |
| `security.KeycloakJwtAuthConverter` | Maps Keycloak `realm_access.roles` → `ROLE_*` authorities |
| `dto.response.ErrorResponse` | Uniform error body (`timestamp, status, error, message, path`) |

Only contracts and the JWT converter are shared — no entities, repositories or controllers — so services stay independently deployable.

---

## 3. Technology stack

| Area | Technology |
|---|---|
| Language / build | Java 17, Maven multi-module (system `mvn` at the root; `mvnw` only inside each service) |
| Framework | Spring Boot **4.0.1** (Spring Framework 7, Spring Security 7, Spring Kafka 4) |
| Web | Spring MVC (`spring-boot-starter-web`), `RestClient` + declarative HTTP interface (`@HttpExchange`) |
| Persistence | PostgreSQL 16, Spring Data JPA/Hibernate (`ddl-auto=validate`), **Flyway** migrations |
| Messaging | Apache Kafka 3.7 (Bitnami legacy image, ZooKeeper mode), Spring Kafka |
| Security | Keycloak 24.0.5, Spring Security OAuth2 Resource Server + OAuth2 Client |
| Mapping / boilerplate | MapStruct 1.6.2 (`defaultComponentModel=spring`), Lombok |
| Resilience | `spring-retry` (`@Retryable` + exponential backoff) on the HTTP client; Spring Kafka `DefaultErrorHandler` for consumers |
| Observability | Spring Boot Actuator, Micrometer Prometheus registry (dependency present) |
| API docs | `springdoc-openapi-starter-webmvc-ui` |
| Testing | JUnit 5, Spring Boot test starters, Testcontainers (Postgres, Kafka) |
| Containers | Docker / Docker Compose, `eclipse-temurin:17-jre-alpine` images |

Spring Boot 4 starter names differ from Boot 3 (`spring-boot-starter-flyway`, `spring-boot-starter-kafka`, `*-test` variants such as `spring-boot-starter-data-jpa-test`). Copy the existing names from a service `pom.xml` when adding starters.

Present in the POMs but **not used by current code**: `spring-boot-starter-thymeleaf`, `spring-boot-starter-webflux`, `kafka-streams`, Redis session starter (commented out).

---

## 4. Services

### 4.1 `petclinic-vet` (port 8081)

Reference implementation of a layered CRUD service. Database: `petclinic-vet`.

```
VetController (/api/v1/vets)
  → VetService / VetServiceImpl (@Transactional)
      → VetRepository (Spring Data JPA) + VetMapper (MapStruct)
      → OutboxService  ── writes integration_outbox row in the SAME transaction
  → Vet (@Entity) → Postgres (schema owned by Flyway)

OutboxRelayScheduler (@Scheduled) ── reads PENDING rows ──► Kafka `petclinic.vet.events`
```

**REST API**

| Method | Path | Description | Roles (secured profiles) |
|---|---|---|---|
| `POST` | `/api/v1/vets` | Create a vet (201) → emits `vet.created` | `VET`, `ADMIN` |
| `POST` | `/api/v1/vets/batch` | Create many vets (201) → one `vet.created` per vet | `VET`, `ADMIN` |
| `GET` | `/api/v1/vets` | List vets | any of `VET CLIENT INSPECTOR ADMIN SERVICE` |
| `GET` | `/api/v1/vets/{id}` | Get a vet (404 if absent) | same as above |
| `PUT` | `/api/v1/vets/{id}` | Update → emits `vet.updated` | `VET`, `ADMIN` |
| `DELETE` | `/api/v1/vets/{id}` | Delete (204) → emits `vet.deleted` | `VET`, `ADMIN` |
| `GET` | `/actuator/health/**` | Health | public |

A sample payload for the batch endpoint is in `services/petclinic-vet/src/main/resources/sample-vet.json`.

Conventions:

- **Strict DTO boundary** — controllers take `dto/request/*` (`@Valid`) and return `dto/response/*`; entities never leave the service layer.
- **Errors** are centralised in `GlobalExceptionHandler` → `ErrorResponse` (404 for `VetNotFoundException`, 400 for bean-validation failures).
- **Audit timestamps** (`createdAt` / `updatedAt`) are set by entity `@PrePersist` / `@PreUpdate`, not by the service layer.
- Table `vet_specialties` / `vet_specialty_assignments` exist in migration V2 but are not used by code yet.

### 4.2 `petclinic-visit` (port 8082)

Books visits. Database: `petclinic-visit`. It is simultaneously a **Kafka consumer** (vet events, booking commands), **producer** (commands, events) and an **OAuth2 client** (to call vet-service).

```
VisitController (/api/v1/visits)
  ├─ GET  → VisitService → VisitRepository
  └─ POST → VisitBookingService.scheduleAsync()
              1. save visit_booking_request (status=PENDING)
              2. send  visit.schedule  command  ──► petclinic.visit.commands (key = vetId)
              3. return 202 Accepted + requestId

VisitCommandListener (group visit-booking-processor)
  → VisitCommandProcessingService.process()
        validate (vet projection, future date, free slot)
        → create Visit + mark request SCHEDULED + emit visit.scheduled
        → or mark request REJECTED + emit visit.rejected

VetEventListener (group vet-projection-updater)
  → VetViewProjectionService.apply() → table vet_view

VisitNotificationBatchListener (group notification-service) ┐ both read
VisitAnalyticsBatchListener    (group analytics-service)    ┘ petclinic.visit.events (batch)
```

**REST API**

| Method | Path | Description | Roles (secured profiles) |
|---|---|---|---|
| `GET` | `/api/v1/visits` | List visits | `VET CLIENT INSPECTOR ADMIN SERVICE` |
| `GET` | `/api/v1/visits/{id}` | Get a visit | same |
| `POST` | `/api/v1/visits` | Request a booking → **202** `VisitBookingResponseDto` (status `PENDING`) | `CLIENT`, `VET`, `ADMIN` |
| `GET` | `/api/v1/visits/requests/{requestId}` | Poll the booking request status | read roles above |

Request body for `POST /api/v1/visits`:

```json
{ "vetId": 1, "petId": 10, "scheduledAt": "2030-01-15T10:30:00", "reason": "Annual checkup" }
```

`vetId` and `petId` are required; `reason` ≤ 1000 chars. The `id` and `status` fields of the DTO are ignored by the async flow.

**Booking request lifecycle** (`visit_booking_request.status`):

| Status | Meaning |
|---|---|
| `PENDING` | Accepted via REST, command sent, not processed yet |
| `SCHEDULED` | Visit created (`visitId` filled) |
| `REJECTED` | Business rule failed; `errorCode` + `errorMessage` filled |

Reject codes: `VET_NOT_AVAILABLE` (vet not in projection or inactive), `PAST_VISIT_DATE`, `SLOT_TAKEN`.

Visit status enum: `SCHEDULED`, `COMPLETED`, `CANCELED`. (Completing/cancelling has no endpoint yet; `visit.cancelled` / `visit.completed` message types are reserved.)

Error mapping in `VisitExceptionHandler`: `404` (visit / booking request not found), `409` (slot taken, invalid status), `400` (past date), `422` (vet projection missing).

**Outbound HTTP client to vet-service** — `VetClient` (declarative `@HttpExchange` interface built by `HttpClientSupport`) with `@Retryable` (3 attempts, 200 ms initial delay, ×2 multiplier: 200 ms → 400 ms) and an OAuth2 client-credentials interceptor. See [§6.5](#65-service-to-service-calls-client-credentials). Today the booking flow validates vets against the local projection, so `VetClient` is wired but **not on the booking path**.

---

## 5. Kafka in detail

### 5.1 Topology

All topics are single-replica (dev setup). Names live in `KafkaTopics` (common-core).

| Topic | Partitions | Cleanup | Key | Producer | Consumers (group) | DLT |
|---|---|---|---|---|---|---|
| `petclinic.vet.events` | 3 | **compact** | `vetId` | vet-service (outbox relay) | visit-service (`vet-projection-updater`) | `petclinic.vet.events.dlt` (3, delete) |
| `petclinic.visit.commands` | 8 | delete | `vetId` | visit-service (`VisitCommandProducer`) | visit-service (`visit-booking-processor`) | `petclinic.visit.commands.dlt` (8, delete) |
| `petclinic.visit.events` | 8 | delete | `visitId` (scheduled) / `requestId` (rejected) | visit-service (`VisitEventProducer`) | `notification-service` (batch), `analytics-service` (batch) | `petclinic.visit.events.dlt` (8, delete) |

Why these choices:

- **`vet.events` is compacted** — Kafka keeps the latest record per `vetId`, so a brand-new visit-service (or one with an empty DB) can rebuild its whole vet projection by reading the topic from the beginning (`auto-offset-reset=earliest`). Since a delete is also an event (`vet.deleted`), the projection marks the vet inactive.
- **`visit.commands` keyed by `vetId`** — all commands for one vet land in the same partition → processed in order by a single consumer → the double-booking check is race-free in the normal case. (A DB unique partial index is the backstop, see §5.7.)
- **8 partitions** on visit topics allow up to 8 parallel consumer instances per group.
- **DLT partition = source partition** — the dead-letter recoverer publishes to the same partition number of the DLT, which is why each DLT has the same partition count as its source topic.

Topics are created in **two redundant ways**:

1. `infrastructure/kafka/topics.sh` (executed by the `kafka-init` container; auto-create is **disabled** on the broker: `KAFKA_CFG_AUTO_CREATE_TOPICS_ENABLE=false`).
2. `NewTopic` beans (`KafkaVetConfig`, `KafkaVisitConfig`) picked up by `KafkaAdmin` at application start when `petclinic.kafka.enabled=true` and `spring.kafka.admin.auto-create` is on. Creation is idempotent; keep both definitions in sync (partitions, cleanup policy) or the first creator wins.

### 5.2 The master switch: `petclinic.kafka.enabled`

Every Kafka bean (`KafkaVetConfig`, `KafkaVisitConfig`, `OutboxRelayScheduler`, all `@KafkaListener` components) is annotated with
`@ConditionalOnProperty(prefix = "petclinic.kafka", name = "enabled", havingValue = "true")`.

| Env var | Property | Default |
|---|---|---|
| `PETCLINIC_KAFKA_ENABLED` | `petclinic.kafka.enabled` | `false` in `application.properties`; `true` in `application-docker.properties` (overridden to `false` by `docker-compose-app.yml` unless you set it; forced `true` by `docker-compose-kafka-overrides.yml`) |
| `SPRING_KAFKA_BOOTSTRAP_SERVERS` | `spring.kafka.bootstrap-servers` | `localhost:9092` (host) / `kafka:9093` (inside Docker) |

With it **off**, the services start without a broker: vet-service still writes outbox rows (they just stay `PENDING`), visit-service listeners don't start (`spring.kafka.listener.auto-startup=${petclinic.kafka.enabled}`) and admin topic creation is off.

Caveat: `VisitCommandProducer` / `VisitEventProducer` are **not** conditional beans. With Kafka off, `POST /api/v1/visits` will try to send and fail — the booking flow requires Kafka.

### 5.3 Message envelope and contracts

Every record value is a `KafkaMessage` (JSON):

```json
{
  "messageId": "2f1c…",          // globally unique, used for de-duplication
  "messageType": "vet.created",  // logical type, independent from Java class names
  "messageVersion": 1,           // payload schema version
  "occurredAt": "2030-01-01T10:00:00Z",
  "correlationId": "2f1c…",      // traces a command → event chain
  "payload": { "vetId": 1, "firstName": "…", "lastName": "…", "specialty": "…", "email": "…", "phoneNumber": "…" }
}
```

- The payload is stored as a Jackson `JsonNode`; consumers convert it to a typed record according to `messageType` / `messageVersion`. This is a lightweight stand-in for a Schema Registry.
- **Type headers are disabled** (`spring.json.add.type.headers=false`) so messages stay language-neutral. Consumers set `spring.json.value.default.type=org.example.core.kafka.KafkaMessage` and trust only `org.example.core.kafka`, `com.fasterxml.jackson.databind`, `java.util`, `java.time`.
- Message types: `vet.created`, `vet.updated`, `vet.deleted`, `visit.schedule` (command), `visit.scheduled`, `visit.rejected` (events); `visit.cancelled` and `visit.completed` are defined but unused.
- `correlationId`: for vet events equals `messageId`; for the booking chain it is the booking `requestId` on the command and the **command id** on resulting events.

### 5.4 Producer configuration

Defined in `application.properties` of both services:

| Property | Value | Why |
|---|---|---|
| `key-serializer` | `StringSerializer` | keys are `vetId` / `visitId` strings |
| `value-serializer` | `JsonSerializer` | JSON envelope |
| `linger.ms` | `20` | wait ≤ 20 ms to batch records, negligible latency |
| `batch.size` | `32768` | 32 KB producer batches |
| `compression.type` | `snappy` | cheaper network/disk |
| `acks` / idempotence | client defaults | modern Kafka clients default to `acks=all` + `enable.idempotence=true` (not set explicitly in the repo) |

`petclinic.kafka.producer.send-timeout-seconds=10` (visit) and `petclinic.kafka.outbox.publish-timeout-seconds=10` (vet) bound the blocking wait on `send(...).get(timeout)`.

### 5.5 Transactional outbox (vet-service)

**Problem:** saving a vet and publishing an event are two systems. If the DB commits and the app crashes before `kafkaTemplate.send`, the event is lost; if we send first and the DB rolls back, we publish a lie.

**Solution implemented:**

1. `VetServiceImpl` (class-level `@Transactional`) saves/updates/deletes the `Vet` and calls `OutboxService.enqueueVet*Event(...)`.
2. `OutboxService` builds a `KafkaMessage`, serialises it to JSON and inserts an `integration_outbox` row with status `PENDING` — **same DB transaction**, no Kafka call. Both rows commit or roll back together.
3. `OutboxRelayScheduler` runs `@Scheduled(fixedDelay = petclinic.kafka.outbox.fixed-delay-ms, default 2000 ms)` in a `@Transactional` method:
   - loads `findTop50ByStatusOrderByCreatedAtAsc(PENDING)` (oldest first, chunks of 50);
   - for each row: deserialises, `kafkaTemplate.send(petclinic.vet.events, eventKey, message).get(timeout)` — **blocks until the broker acknowledges**;
   - success → `markPublished()` (`PUBLISHED`, `published_at` set, `last_error` cleared);
   - failure → `markFailed(error, MAX_RETRIES=10)`: `retry_count++`, `last_error` stored, status stays `PENDING` until `retry_count >= 10`, then becomes **`FAILED`** (parked for manual inspection, no longer polled).
4. Schedule is enabled by `@EnableScheduling` in `KafkaVetConfig` (only when Kafka is enabled).

`integration_outbox` columns: `id (UUID)`, `aggregate_type` (`Vet`), `aggregate_id`, `event_type`, `event_key` (= vet id → Kafka key), `payload` (serialised `KafkaMessage`, TEXT), `status`, `retry_count`, `last_error`, `created_at`, `published_at`; index `(status, created_at)`.

Delivery semantics: **at-least-once, ordered per vet**. If the app crashes between the broker ack and the commit that flips the row to `PUBLISHED`, the row is re-sent → consumers must be idempotent (they are, §5.6).

Retry/backoff of the outbox is *time-based polling*: a failed row is retried on the next tick (fixed delay ~2 s plus up to 10 s send timeout per attempt) — there is **no exponential backoff**, only a hard cap of 10 attempts per row, after which it is parked as `FAILED` (so a broker outage lasting a few minutes can park rows; see §12).

Useful operational queries:

```sql
SELECT status, count(*) FROM integration_outbox GROUP BY status;
SELECT id, event_type, retry_count, last_error FROM integration_outbox WHERE status = 'FAILED';
-- re-drive parked rows after fixing the cause:
UPDATE integration_outbox SET status = 'PENDING', retry_count = 0 WHERE status = 'FAILED';
```

### 5.6 Consumers: record vs batch, retry, DLT, idempotency

`KafkaVisitConfig` defines two `ConcurrentKafkaListenerContainerFactory<String, KafkaMessage>` beans sharing one error handler.

| Factory | Mode | Used by | Group | Topic |
|---|---|---|---|---|
| `kafkaRecordListenerContainerFactory` | **record** (one message per invocation) | `VetEventListener` | `vet-projection-updater` | `petclinic.vet.events` |
| `kafkaRecordListenerContainerFactory` | record | `VisitCommandListener` | `visit-booking-processor` | `petclinic.visit.commands` |
| `kafkaBatchListenerContainerFactory` (`setBatchListener(true)`) | **batch** (`List<KafkaMessage>` per poll) | `VisitNotificationBatchListener` | `notification-service` | `petclinic.visit.events` |
| `kafkaBatchListenerContainerFactory` | batch | `VisitAnalyticsBatchListener` | `analytics-service` | `petclinic.visit.events` |

**Why two groups on `visit.events`?** Consumer-group demo: each group gets the *full* stream independently (notification vs analytics), without stealing records from each other or from the booking processor.

**Global consumer settings** (`application.properties` of visit):

| Property | Value | Effect |
|---|---|---|
| `auto-offset-reset` | `earliest` | new group starts from the beginning (rebuilds projections) |
| `enable-auto-commit` | `false` | Spring commits offsets, not the Kafka client timer |
| `listener.ack-mode` | `record` | intended: commit after each record. **Nuance:** both container factories are created manually with `new ConcurrentKafkaListenerContainerFactory`, so Boot's `spring.kafka.listener.*` properties are *not* applied to them; the effective ack mode is Spring Kafka's default `BATCH` (offsets committed after all records returned by a poll are processed). The `consumer.*` properties (deserializers, `earliest`, no auto-commit) do apply because they come from the shared `ConsumerFactory`. |
| `listener.type` | `single` | same nuance — irrelevant for the manual factories; batch mode is set explicitly with `setBatchListener(true)` |
| `listener.auto-startup` | `${petclinic.kafka.enabled}` | same nuance; listeners are in practice gated by their `@ConditionalOnProperty` (no Kafka ⇒ no listener beans) |
| Concurrency | default (`1`) per listener | one consumer thread per container |
| Batch size | Kafka defaults (`max.poll.records=500`) | a batch is "whatever one poll returned" — no custom `fetch.min.bytes` / `max.poll.records` tuning |

**Retry + backoff + DLT policy** (single shared `DefaultErrorHandler`):

```java
new DefaultErrorHandler(
    new DeadLetterPublishingRecoverer(template, (rec, ex) -> new TopicPartition(dltTopicFor(rec.topic()), rec.partition())),
    new FixedBackOff(1_000L, 2L));          // 1 s pause, 2 retries
```

- Both factories get the same `DefaultErrorHandler` bean. A listener exception is **not** swallowed — it propagates to the error handler. There is deliberately no `try/catch` in the listeners.
- The failed record is re-fetched (`seek`) and re-delivered after **1 s**, up to **2 retries** → **3 attempts in total**.
- After the last failure the recoverer publishes the original record to `<topic>.dlt`, **same partition number**, with Spring's exception headers (`kafka_dlt-exception-message`, `kafka_dlt-original-topic`, offset, partition, …), then the offset is committed and consumption moves on. A poison pill therefore never blocks a partition forever.
- The DLT mapping is in `dltTopicFor(...)`: `vet.events → vet.events.dlt`, `visit.commands → visit.commands.dlt`, `visit.events → visit.events.dlt`, otherwise `<topic>.dlt`.
- Backoff is **fixed**, not exponential (the exponential one is the HTTP client's `@Retryable`, §4.2). Nothing consumes the DLTs — they are for inspection / manual replay.
- The same handler is attached to the batch factory. For a batch listener, an exception that is not a `BatchListenerFailedException` makes the whole batch retry, and when exhausted the recoverer is invoked for each record of the batch. The demo batch listeners only log, so they practically never fail.

Reading a DLT:

```powershell
docker exec -it petclinic-kafka /opt/bitnami/kafka/bin/kafka-console-consumer.sh `
  --bootstrap-server localhost:9092 --topic petclinic.visit.commands.dlt --from-beginning `
  --property print.headers=true --property print.key=true
```

**Idempotency** (`IdempotencyService` + table `processed_kafka_message`, unique `(message_id, consumer_group)`):

1. The record listeners are `@Transactional`.
2. First they call `alreadyProcessed(messageId, group)`; if yes → log + return (offset gets committed, duplicate ignored).
3. Otherwise they apply the business effect and `markProcessed(...)` **in the same DB transaction**. If a concurrent consumer already inserted the marker, the `DataIntegrityViolationException` is caught and ignored.

This gives *effectively-once* effects on top of at-least-once delivery. The batch demo listeners are not idempotent (they only log).

### 5.7 End-to-end flows

**A. Vet change → visit-service projection**

```
POST /api/v1/vets
  └─ TX: INSERT vets + INSERT integration_outbox(PENDING)            [vet-service]
OutboxRelayScheduler (every 2 s)
  └─ send(petclinic.vet.events, key=vetId, {type=vet.created,…}).get()  → mark PUBLISHED
VetEventListener (group vet-projection-updater)                      [visit-service]
  └─ dedupe → VetViewProjectionService.apply()
        vet.created | vet.updated → upsert vet_view (active=true)
        vet.deleted               → active=false (unknown vet: ignored)
     → markProcessed
```

**B. Async visit booking**

```
POST /api/v1/visits                                        [visit-service, REST]
  1. INSERT visit_booking_request(PENDING)  (requestId, commandId)
  2. send visit.schedule → petclinic.visit.commands, key=vetId (waits for broker ack)
  3. 202 Accepted { requestId, status: PENDING, … }

VisitCommandListener (group visit-booking-processor), @Transactional
  1. reject unknown message types (IllegalArgumentException → retry → DLT)
  2. dedupe by messageId
  3. VisitCommandProcessingService.process():
       request not PENDING          → skip (already done)
       vet not active in vet_view   → REJECTED  VET_NOT_AVAILABLE
       scheduledAt null/in the past → REJECTED  PAST_VISIT_DATE
       slot already SCHEDULED       → REJECTED  SLOT_TAKEN
       otherwise INSERT visit(SCHEDULED), request → SCHEDULED
       publish visit.scheduled (key=visitId) or visit.rejected (key=requestId)
       unique partial index violation → REJECTED SLOT_TAKEN
  4. markProcessed

GET /api/v1/visits/requests/{requestId}  → poll until status ≠ PENDING
```

Concurrency guards for double booking: (1) per-vet partition ordering, (2) the existence check, (3) the DB backstop `CREATE UNIQUE INDEX ux_visit_vet_scheduled_slot ON visit (vet_id, scheduled_at) WHERE status = 'SCHEDULED'` (migration V5) — cancelled/completed visits free the slot.

### 5.8 Things worth knowing (Kafka)

- **Eventual consistency:** immediately after creating a vet, a booking for it may be rejected with `VET_NOT_AVAILABLE` until the relay (≤ ~2 s) and the listener have caught up.
- **Visit-side publishing is not outboxed.** `VisitBookingService.scheduleAsync` saves the request and then sends the command (not in a transaction); `VisitCommandProcessingService` publishes events with a fire-and-forget `send` inside the listener transaction. A failure between "DB commit" and "send" can therefore leave a request `PENDING` (command lost) or lose an event. For production, apply the same outbox pattern as vet-service.
- **Re-delivery on retry:** the listener's DB transaction rolls back on exception but a Kafka `send` that already happened does not. A retried command can therefore emit its result event more than once, each with a **new random `messageId`**, so even an idempotent downstream consumer could not de-duplicate it by id (use `correlationId`/`requestId` for that).
- Kafka runs in **ZooKeeper mode** on `bitnamilegacy/*` images with two listeners: `PLAINTEXT://localhost:9092` for the host, `INTERNAL://kafka:9093` for containers.

---

## 6. Keycloak and security in detail

### 6.1 Deployment

`infrastructure/keycloak/docker-compose.yml`:

| Item | Value |
|---|---|
| Image | `quay.io/keycloak/keycloak:24.0.5`, command `start-dev --import-realm` |
| HTTP port | **8180** (`KC_HTTP_PORT`) |
| Admin console | `http://keycloak:8180` — user `admin` / password `admin` (dev only) |
| Backing DB | dedicated `keycloak-db` (Postgres 16, host port 5434) |
| Realm import | `realm-export.json` mounted to `/opt/keycloak/data/import/` — imported **only on first start of an empty DB** |
| Hostname | `KC_HOSTNAME=keycloak` — fixes the token `iss` claim to `http://keycloak:8180/realms/petclinic` |
| Networks | `keycloak-net` (own DB) and `petclinic-net` (shared with services) |

> **Add `127.0.0.1 keycloak` to your hosts file** (`C:\Windows\System32\drivers\etc\hosts`). Tokens are issued with `iss = http://keycloak:8180/realms/petclinic`. Containers resolve `keycloak` through Docker DNS; a browser/Postman/IDE-run service on the host needs the hosts entry, otherwise issuer validation fails (a token minted via `localhost:8180` would carry a different `iss`).

To change the realm, edit `realm-export.json` **and** recreate the Keycloak DB volume (`docker compose down -v` for the Keycloak stack), or change it in the admin console.

### 6.2 Realm `petclinic`

- Self-registration disabled, login with e-mail allowed, duplicate e-mails disallowed, password reset allowed.
- **Realm roles**

| Role | Meaning |
|---|---|
| `ADMIN` | Administrator |
| `VET` | Veterinarian |
| `CLIENT` | Pet owner |
| `INSPECTOR` | Veterinary inspection user (read-only) |
| `SERVICE` | Machine-to-machine service account |

- **Demo users** (dev passwords, non-temporary):

| Username | Password | Role |
|---|---|---|
| `admin` | `admin123` | `ADMIN` |
| `vet1` | `vet123` | `VET` |
| `client1` | `client123` | `CLIENT` |
| `service-account-visit-service` | — (service account of the `visit-service` client) | `SERVICE` |

There is no demo user with `INSPECTOR`; the role exists only for the read rules.

### 6.3 Clients

| Client ID | Type | Flows | Purpose | Used by |
|---|---|---|---|---|
| `petclinic-test` | **public** | Authorization Code + **PKCE (S256)**; direct-access (password) grant **off**; service accounts off | Obtain **end-user tokens** from Postman/browser to exercise the APIs as `admin`, `vet1`, `client1` | Humans / Postman. Redirect URIs: `https://oauth.pstmn.io/v1/callback`, `http://localhost[:8081]/*`, `http://127.0.0.1[:8081]/*`, `http://localhost/callback`, `http://127.0.0.1/callback`. No secret. |
| `visit-service` | **confidential** (secret `visit-service-secret`) | **Client Credentials** only (service account enabled, standard flow off) | **Machine identity of petclinic-visit** for calling vet-service. Its service-account user has role `SERVICE`. Carries an **audience mapper** that adds `vet-service` to the access token's `aud`. | `petclinic-visit` OAuth2 client registration `vet` (`spring.security.oauth2.client.registration.vet.*`) |
| `vet-service` | **confidential** (secret `vet-service-secret`) | Client Credentials enabled (service account), standard flow off | Reserved identity for vet-service as a caller and the **audience name** (`vet-service`) targeted by the mapper above. | Not used by current code (vet-service makes no outbound calls). Kept for symmetry / future vet → other calls. |

Notes on the audience: the `aud` claim is present but **resource servers don't validate it** (only issuer + signature + expiry). Enforcing it would need a custom `JwtValidator`.

Why no `directAccessGrantsEnabled` anywhere: the password grant is deprecated in OAuth 2.1; humans use the authorization code flow with PKCE.

### 6.4 Resource-server side (both services)

Active only in profiles `docker`, `prod`, `local` (see §9); otherwise an **open** filter chain (`permitAll`, CSRF off, stateless) keeps `mvn test` / IDE runs frictionless.

Secured filter chain (identical shape in both services):

```
csrf: disabled          session: STATELESS
/actuator/health/**                 → permitAll
GET  /api/v1/vets|visits/**         → hasAnyRole(VET, CLIENT, INSPECTOR, ADMIN, SERVICE)
other /api/v1/vets/**               → hasAnyRole(VET, ADMIN)                  (vet-service)
other /api/v1/visits/**             → hasAnyRole(CLIENT, VET, ADMIN)           (visit-service)
anything else                       → authenticated
oauth2ResourceServer.jwt  + KeycloakJwtAuthConverter
```

- `spring.security.oauth2.resourceserver.jwt.issuer-uri=${KEYCLOAK_ISSUER_URI:http://keycloak:8180/realms/petclinic}`. Spring builds a **lazy** `JwtDecoder` from OIDC discovery, so the service starts even if Keycloak is briefly down; the first authenticated request triggers discovery. JWKS signature keys are fetched and cached from Keycloak.
- `@EnableMethodSecurity` is on, so `@PreAuthorize` can be added to methods.
- **`KeycloakJwtAuthConverter`** (common-core): Keycloak puts realm roles in `realm_access.roles`, which Spring does not read by default. The converter merges the default scope authorities (`SCOPE_*`) with `ROLE_<role>` for each realm role, so `hasRole('VET')` works. The principal name is `preferred_username`, falling back to `sub`.
- Unauthenticated → `401`, authenticated without a permitted role → `403`.

### 6.5 Service-to-service calls (client credentials)

visit-service → vet-service `GET /api/v1/vets/{id}`:

```
VetClient.getVetById()                (HTTP interface proxy over RestClient)
 └─ OAuth2ClientCredentialsInterceptor
      └─ OAuth2AuthorizedClientManager.authorize("vet")
           └─ POST http://keycloak:8180/realms/petclinic/protocol/openid-connect/token
                 grant_type=client_credentials, client_id=visit-service, client_secret=…
           ← access_token (role SERVICE in realm_access.roles, aud includes vet-service)
      └─ header  Authorization: Bearer <token>   (token cached in memory until expiry, then re-fetched)
 └─ GET http://<vet-host>:8081/api/v1/vets/{id}
      vet-service validates issuer/signature, maps SERVICE → ROLE_SERVICE,
      GET rule allows SERVICE → 200
```

Implementation notes:

- `VetClientConfig` registers `AuthorizedClientServiceOAuth2AuthorizedClientManager` (service-based: **works outside an HTTP request**, which is what Kafka listeners and schedulers need). It is `@ConditionalOnBean(ClientRegistrationRepository)` — only present when an OAuth2 client registration is configured (docker/local profiles). In the open profile the interceptor is simply not added and calls go unauthenticated.
- Registration (`application-docker.properties` / `application-local.properties`):
  - `spring.security.oauth2.client.provider.keycloak.token-uri` ← `KEYCLOAK_TOKEN_URI`
  - `…registration.vet.client-id` ← `VISIT_CLIENT_ID` (default `visit-service`)
  - `…registration.vet.client-secret` ← `VISIT_CLIENT_SECRET` (default `visit-service-secret`)
  - `…registration.vet.authorization-grant-type=client_credentials`
  - `clients.vet.base-url` ← `CLIENTS_VET_BASE_URL` (default `http://localhost:8081`) bound by `ClientsProperties`.
- **`TokenRelayInterceptor`** is the alternative: forwards the *current user's* JWT downstream so vet-service authorises the original user. It is present but unused; swap it into `VetClientConfig` when the callee must see the end user.
- `VetClient` retries (`@Retryable`, 3 attempts, 200 ms ×2) on `ResourceAccessException`, `HttpServerErrorException` and `HttpClientErrorException` (note: this also retries 4xx such as 404/403, which is rarely desirable).

### 6.6 Getting a token manually

User token (after you added the hosts entry), using the `petclinic-test` public client with the authorization-code flow + PKCE — easiest in **Postman → Authorization → OAuth 2.0**: Auth URL `http://keycloak:8180/realms/petclinic/protocol/openid-connect/auth`, Access Token URL `http://keycloak:8180/realms/petclinic/protocol/openid-connect/token`, Client ID `petclinic-test`, "Code challenge method: SHA-256", callback `https://oauth.pstmn.io/v1/callback`.

Service token (what visit-service does):

```powershell
curl.exe -s -X POST http://localhost:8180/realms/petclinic/protocol/openid-connect/token `
  -d "grant_type=client_credentials" -d "client_id=visit-service" -d "client_secret=visit-service-secret"
```

> A token requested at `localhost:8180` may carry `iss=http://localhost:8180/…`; with `KC_HOSTNAME=keycloak` Keycloak normally forces the configured hostname, but if you see 401 "invalid issuer", request the token via `http://keycloak:8180`.

Call an API:

```powershell
curl.exe -H "Authorization: Bearer $TOKEN" http://localhost:8081/api/v1/vets
```

Because the password grant is disabled, there is no one-line "username/password → token" curl; use Postman or temporarily enable *Direct access grants* on `petclinic-test` in the admin console.

### 6.7 Security caveats (dev defaults)

All secrets in the repo (`visit-service-secret`, `vet-service-secret`, DB `12345`, Keycloak `admin/admin`, demo user passwords) are **development defaults**. In real deployments: inject `VISIT_CLIENT_SECRET` and DB credentials from a secret store, run Keycloak with `start` (not `start-dev`) behind TLS, and re-export a realm without hard-coded credentials. Verbose DEBUG/TRACE security logging is enabled in `application.properties` — remove for production (tokens are partially logged by the interceptor at DEBUG).

---

## 7. Database and migrations

One Postgres 16 container (`petclinic-db`) hosts two databases created by `postgres-init/01-create-databases.sql` **only on first start of an empty volume**: `petclinic-vet`, `petclinic-visit`. Each service has its own Flyway history.

- Flyway owns the schema (`classpath:db/migration`, `V<n>__*.sql`); Hibernate only validates (`ddl-auto=validate`). Add a new versioned migration rather than editing an applied one (`validate-on-migrate=true` will fail fast; `clean-disabled=true`, `baseline-on-migrate=false`).

| Service | Migration | Content |
|---|---|---|
| vet | V1 | `vets` |
| vet | V2 | `vet_specialties`, `vet_specialty_assignments` (not used by code yet) |
| vet | V3 | `integration_outbox` + index `(status, created_at)` |
| visit | V1 | `visit` |
| visit | V2 | `vet_view` (projection; `vet_id` unique, `active` flag) |
| visit | V3 | `processed_kafka_message` (unique `message_id + consumer_group`) |
| visit | V4 | `visit_booking_request` (`command_id` unique; status, error fields) |
| visit | V5 | partial unique index `ux_visit_vet_scheduled_slot (vet_id, scheduled_at) WHERE status='SCHEDULED'` |

Host access (from the compose files): app DB `localhost:5433` (user `postgres`, password `12345`), Keycloak DB `localhost:5434`. Inside Docker both are on port 5432 under their service names. Local default datasource URL in `application.properties` is `localhost:5432`, i.e. a Postgres of your own on the standard port — use `SPRING_DATASOURCE_URL` to point it at `localhost:5433`.

---

## 8. Infrastructure and Docker Compose

| File | Starts |
|---|---|
| `infrastructure/kafka/docker-compose.yml` | `petclinic-zookeeper` (2181), `petclinic-kafka` (9092 host / 9093 internal), `petclinic-kafka-init` (runs `topics.sh`, exits) |
| `infrastructure/keycloak/docker-compose.yml` | `keycloak` (8180) + `keycloak-db` |
| `infrastructure/redis/docker-compose.yml` | `redis:7` (6379, AOF) — **not used by services yet** |
| `infrastructure/compose/docker-compose-app.yml` | `postgres` (host 5433), `vet-service` (8081), `visit-service` (8082) — images built from the local `target/*.jar` |
| `infrastructure/compose/docker-compose-kafka-overrides.yml` | Sets `PETCLINIC_KAFKA_ENABLED=true`, `SPRING_KAFKA_BOOTSTRAP_SERVERS=kafka:9093` and `depends_on: kafka healthy` for both services |
| `infrastructure/compose/docker-compose-full.yml` | `include`s kafka + keycloak + app + kafka overrides (redis and monitoring commented out) |
| `infrastructure/compose/docker-compose-monitoring.yml` | bare Prometheus (9090) + Grafana (3000) — no scrape config yet |

Networks: services join `default` (to reach `postgres`) and `petclinic-net` (shared with Kafka and Keycloak; same-named networks are merged by `include`).

Containers use `eclipse-temurin:17-jre-alpine` and copy a **locally built jar** (`Dockerfile-vet`, `Dockerfile-visit`), so build the jars before `docker compose up --build`. (The `EXPOSE 8080` line in the Dockerfiles is cosmetic; apps listen on 8081/8082.)

---

## 9. Spring profiles and configuration

| Profile | Security | Kafka default | Notes |
|---|---|---|---|
| *(none)* — tests, IDE | **open** (`permitAll`) | off | Fast local work |
| `local` | secured | off (unless env var) | visit only has `application-local.properties` (issuer, OAuth2 client, vet URL). vet-service has no `application-local.properties`, so supply `KEYCLOAK_ISSUER_URI` via env there |
| `docker` | secured | on (`application-docker.properties`), but compose passes `PETCLINIC_KAFKA_ENABLED` (default `false`) | Used by compose |
| `prod` | secured | — | No prod properties file exists yet |

Main environment variables:

| Variable | Used by | Meaning |
|---|---|---|
| `SPRING_PROFILES_ACTIVE` | both | `docker` / `local` / … |
| `SPRING_DATASOURCE_URL / USERNAME / PASSWORD` | both | override local Postgres defaults |
| `PETCLINIC_KAFKA_ENABLED` | both | master Kafka switch (§5.2) |
| `SPRING_KAFKA_BOOTSTRAP_SERVERS` | both | broker address |
| `KEYCLOAK_ISSUER_URI` | both | JWT issuer for resource-server validation |
| `KEYCLOAK_TOKEN_URI` | visit | token endpoint for client credentials |
| `VISIT_CLIENT_ID`, `VISIT_CLIENT_SECRET` | visit | M2M client credentials |
| `CLIENTS_VET_BASE_URL` | visit | vet-service base URL (default `http://localhost:8081`; use `http://vet-service:8081` inside Docker) |
| `petclinic.kafka.outbox.fixed-delay-ms` | vet | outbox poll delay (2000) |
| `petclinic.kafka.outbox.publish-timeout-seconds` | vet | broker ack wait (10) |
| `petclinic.kafka.producer.send-timeout-seconds` | visit | command send wait (10) |

---

## 10. How to build, run and try it

Prerequisites: JDK 17, Maven 3.9+, Docker (Desktop), and `127.0.0.1 keycloak` in your hosts file when using Keycloak from the host.

### 10.1 Build

```powershell
mvn clean install                         # all modules + tests
mvn -pl libraries/common-core install     # shared library only (needed before building a service alone)
mvn -pl services/petclinic-vet -am clean package -DskipTests     # jar for the Docker image
mvn -pl services/petclinic-visit -am clean package -DskipTests
```

(`services/*/build.sh` wrap the `package` command.)

### 10.2 Option A — everything in Docker (demo)

```powershell
mvn -pl services/petclinic-vet,services/petclinic-visit -am clean package -DskipTests
cd infrastructure/compose
docker compose -f docker-compose-full.yml up --build
```

Wait for Kafka (`kafka-init` creates topics) and Keycloak (first start imports the realm). Endpoints: vet `http://localhost:8081`, visit `http://localhost:8082`, Keycloak `http://keycloak:8180`.

Note: in the `docker` profile visit-service's `CLIENTS_VET_BASE_URL` defaults to `http://localhost:8081`, which inside a container is the container itself. Set `CLIENTS_VET_BASE_URL=http://vet-service:8081` (e.g. under `visit-service.environment`) if you use `VetClient` from inside Docker.

### 10.3 Option B — infra in Docker, services from the IDE/Maven

```powershell
docker compose -f infrastructure/kafka/docker-compose.yml up -d
docker compose -f infrastructure/keycloak/docker-compose.yml up -d
docker compose -f infrastructure/compose/docker-compose-app.yml up -d postgres
$env:SPRING_DATASOURCE_URL="jdbc:postgresql://localhost:5433/petclinic-vet"
$env:PETCLINIC_KAFKA_ENABLED="true"
mvn -pl services/petclinic-vet spring-boot:run
```

Run visit with its own datasource URL (`.../petclinic-visit`), port 8082 and, if you want security, `SPRING_PROFILES_ACTIVE=local`. Without a profile everything is open and no token is needed.

### 10.4 Option C — self-contained dev run

`TestPetclinicVetApplication` (in `src/test`) boots the app with Testcontainers. Note that the container beans in `TestcontainersConfiguration` are currently commented out, so you need your own Postgres/Kafka (Option B) for the moment.

### 10.5 Try the flow (open profile, Kafka enabled)

```powershell
# 1. create a vet  → outbox → Kafka → visit projection
curl.exe -X POST http://localhost:8081/api/v1/vets -H "Content-Type: application/json" `
  -d '{\"firstName\":\"James\",\"lastName\":\"Carter\",\"specialty\":\"Surgery\",\"email\":\"james@petclinic.com\",\"phoneNumber\":\"+1-202-555-0143\"}'

# 2. wait ~2-3 s, then request a visit (use a future date)
curl.exe -X POST http://localhost:8082/api/v1/visits -H "Content-Type: application/json" `
  -d '{\"vetId\":1,\"petId\":10,\"scheduledAt\":\"2030-01-15T10:30:00\",\"reason\":\"Checkup\"}'
# → 202 { "requestId": "…", "status": "PENDING" }

# 3. poll the result
curl.exe http://localhost:8082/api/v1/visits/requests/<requestId>      # SCHEDULED or REJECTED
curl.exe http://localhost:8082/api/v1/visits

# 4. repeat step 2 with the same time → REJECTED / SLOT_TAKEN
```

Inspect Kafka:

```powershell
docker exec -it petclinic-kafka /opt/bitnami/kafka/bin/kafka-topics.sh --bootstrap-server localhost:9092 --list
docker exec -it petclinic-kafka /opt/bitnami/kafka/bin/kafka-console-consumer.sh --bootstrap-server localhost:9092 --topic petclinic.vet.events --from-beginning --property print.key=true
docker exec -it petclinic-kafka /opt/bitnami/kafka/bin/kafka-consumer-groups.sh --bootstrap-server localhost:9092 --describe --all-groups
```

Compose lifecycle cheat-sheet: `docker compose stop` keeps containers/volumes; `down` removes containers and networks, keeps volumes; `down -v` also wipes data (needed to re-run the Postgres init script or re-import the Keycloak realm).

---

## 11. Testing

```powershell
mvn -pl services/petclinic-vet test
mvn -pl services/petclinic-vet test -Dtest=VetMapperTest
mvn -pl services/petclinic-vet test -Dtest=VetMapperTest#methodName
```

- Existing tests: `VetMapperTest` (unit), `PetclinicVetApplicationTests` (context load, imports `TestcontainersConfiguration`), a placeholder in visit.
- `@SpringBootTest` tests need **Docker** (Testcontainers + `@ServiceConnection`), but the container beans in vet's `TestcontainersConfiguration` are currently commented out — re-enable them (Postgres + Kafka) before relying on the context test.
- The test profile is the *open* one, so no tokens are needed. Surefire runs with `--add-opens=java.base/java.net=ALL-UNNAMED` (root `pom.xml`); keep it.
- Coverage of the Kafka/outbox/security flows is currently manual (see §10.5); good next tests: outbox relay with `@EmbeddedKafka`/Testcontainers, idempotent listener, `KeycloakJwtAuthConverter`, role matrix with `spring-security-test` JWTs.

---

## 12. Nuances, gotchas and known limitations

1. **Install `common-core` first** when building a single service (`mvn -pl libraries/common-core install`).
2. **Outbox parks events after 10 failed attempts** (at least ~20 s, more when sends time out). If Kafka is down longer, rows become `FAILED` and are *not* retried automatically — re-set them to `PENDING` (see §5.5). Consider time-based backoff or a larger limit.
3. **Outbox relay has no row locking** (`SELECT` without `FOR UPDATE SKIP LOCKED`). Running several vet-service instances may publish a row twice; consumers de-dupe, but ordering is only guaranteed with a single relay.
4. **Visit-side dual write** (command/event sends are not outboxed) — see §5.8.
5. **Kafka must be on for booking.** `POST /api/v1/visits` needs the producer; with `PETCLINIC_KAFKA_ENABLED=false` it fails.
6. **Projection lag:** new vets are bookable only after the event round trip.
7. **`visit.events` consumers are demo-only** (log, not idempotent). `VisitServiceImpl.createVisit` (synchronous path) still exists but is **not exposed** by the controller.
8. **`@Retryable` on `VetClient` retries 4xx** as well as 5xx / I/O errors.
9. **Audience (`aud`) is not validated** by the resource servers; only issuer, signature and expiry.
10. **Issuer / hostname coupling:** `KC_HOSTNAME=keycloak` ⇒ hosts-file entry needed on the host machine; the issuer URI must match exactly.
11. **Actuator/Prometheus:** the Prometheus registry is on the classpath, but no `management.endpoints.web.exposure.*` is configured, so only the default endpoints (`health`) are exposed over HTTP; `prometheus.yml` is empty. Expose `prometheus` and add a scrape job to finish the monitoring story.
12. **Redis** compose file and sessions starter exist but are not wired.
13. **Compose Kafka toggle:** `docker-compose-app.yml` defaults `PETCLINIC_KAFKA_ENABLED=false`; only the full stack (via the overrides file) turns it on.
14. **Kafka image/versions:** Bitnami legacy images (ZooKeeper mode, Kafka 3.7.1) — plan a move to KRaft and maintained images.
15. **Compacted `vet.events`:** compaction keeps the latest record per key *eventually* (not immediately). Deletes are regular `vet.deleted` events rather than null-value tombstones, so a deleted vet's last record stays in the topic forever.
16. **`CLAUDE.md` is partly outdated** — it says `petclinic-visit` is an empty scaffold; it is now a full service.
17. Dockerfiles copy a prebuilt jar; there is no multi-stage build yet.

---

## 13. Troubleshooting

| Symptom | Likely cause / fix |
|---|---|
| `401` with "invalid issuer" | Token `iss` ≠ `KEYCLOAK_ISSUER_URI`. Use `http://keycloak:8180` everywhere and add the hosts entry. |
| `401` right after start, Keycloak was down | Decoder is lazy; retry once Keycloak is healthy. |
| `403` on write | Role missing: vet writes need `VET`/`ADMIN`; visit writes need `CLIENT`/`VET`/`ADMIN`. Check `realm_access.roles` in the token (jwt.io). |
| Booking stays `PENDING` | Kafka disabled, listener not started, or command send failed — check logs for `Received visit command`; check `visit.commands.dlt`. |
| Booking `REJECTED` `VET_NOT_AVAILABLE` | Vet event not consumed yet, vet deleted, or outbox rows stuck: `SELECT * FROM integration_outbox`. |
| Outbox rows stay `PENDING` | `PETCLINIC_KAFKA_ENABLED` is false or broker unreachable (`SPRING_KAFKA_BOOTSTRAP_SERVERS`). Use `localhost:9092` from the host, `kafka:9093` in Docker. |
| App cannot connect to Postgres from host | Compose maps Postgres to **5433**, defaults assume 5432. Set `SPRING_DATASOURCE_URL`. |
| Realm changes not applied | `--import-realm` runs once; wipe `keycloak-db-data` (`docker compose -f infrastructure/keycloak/docker-compose.yml down -v`). |
| Second DB missing | Init script runs only on an empty volume: `down -v` on the app compose. |
| Messages in a `.dlt` topic | A listener failed 3 times; read the `kafka_dlt-exception-*` headers for the cause. |
