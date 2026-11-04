# Kafka implementation guide

This document maps the educational Kafka task to the implemented code.

## How to run locally with the full stack

From the repository root:

```powershell
docker compose -f infrastructure/compose/docker-compose-full.yml up --build
```

Kafka is exposed in two ways:

- host tools / local Spring Boot runs: `localhost:9092`
- containers in compose: `kafka:9093`

Topics are bootstrapped by `infrastructure/kafka/topics.sh` through the `kafka-init` service.
Kafka integration is guarded by `petclinic.kafka.enabled`:

- default `application.properties`: `false`, so unit/context tests and non-Kafka local runs do not
  try to connect to `localhost:9092`;
- `docker-compose-full.yml`: enables Kafka through
  `infrastructure/compose/docker-compose-kafka-overrides.yml`;
- `docker-compose-app.yml`: keeps Kafka disabled by default so the app stack can still be run without
  the Kafka compose file.

## Implementation map

### 1. Kafka message design

Shared contracts live in `libraries/common-core/src/main/java/org/example/core/kafka/`:

- `KafkaMessage.java` — versioned envelope with `messageId`, `messageType`, `messageVersion`, `occurredAt`, `correlationId`, `payload`.
- `KafkaMessageTypes.java` — stable logical message type names such as `vet.created`, `visit.schedule`, `visit.scheduled`.
- `VetEventPayload.java`, `VisitScheduleCommandPayload.java`, `VisitEventPayload.java` — public payload contracts.

The envelope deliberately uses `JsonNode payload`; consumers deserialize by `messageType` and `messageVersion` rather than relying on Java class headers.

### 2. Key selection

Keys are selected by business ordering requirements:

- Vet lifecycle events use key = `vetId` in `OutboxService.java` and `OutboxRelayScheduler.java`.
- Visit schedule commands use key = `vetId` in `VisitCommandProducer.java`, so commands for one vet are ordered in one partition.
- Visit domain events use key = `visitId` for scheduled visits and `requestId` for rejected requests in `VisitCommandProcessingService.java`.

### 3. Partitioning

Topic partition counts are declared in:

- `services/petclinic-vet/src/main/java/org/example/petclinicvet/kafka/config/KafkaVetConfig.java`
- `services/petclinic-visit/src/main/java/org/example/petclinicvisit/kafka/config/KafkaVisitConfig.java`
- `infrastructure/kafka/topics.sh`

Current layout:

- `petclinic.vet.events` — 3 partitions, compacted
- `petclinic.visit.commands` — 8 partitions
- `petclinic.visit.events` — 8 partitions
- DLT topics mirror the source topic partition count

### 4. Batching

Producer batching is configured in both services:

- `services/petclinic-vet/src/main/resources/application.properties`
- `services/petclinic-visit/src/main/resources/application.properties`

Important settings:

- `linger.ms=20`
- `batch.size=32768`
- `compression.type=snappy`

Consumer batching is demonstrated by:

- `VisitNotificationBatchListener.java`
- `VisitAnalyticsBatchListener.java`
- `KafkaVisitConfig#kafkaBatchListenerContainerFactory`

### 5. Consumer groups

Implemented groups:

- `vet-projection-updater` — `VetEventListener.java`
- `visit-booking-processor` — `VisitCommandListener.java`
- `notification-service` — `VisitNotificationBatchListener.java`
- `analytics-service` — `VisitAnalyticsBatchListener.java`

Notification and analytics read the same `petclinic.visit.events` topic independently.

### 6. Outbox pattern

Vet service implements the transactional outbox pattern:

- DB migration: `services/petclinic-vet/src/main/resources/db/migration/V3__create_integration_outbox_table.sql`
- Entity: `IntegrationOutboxEvent.java`
- Repository: `IntegrationOutboxEventRepository.java`
- Writer: `OutboxService.java`
- Relay: `OutboxRelayScheduler.java`
- Business integration: `VetServiceImpl.java`

`VetServiceImpl` writes the vet change and outbox row in the same transaction. `OutboxRelayScheduler` later publishes to Kafka and marks rows as `PUBLISHED`.

### 7. Idempotency

Visit service stores processed Kafka message ids:

- DB migration: `V3__create_processed_kafka_message_table.sql`
- Entity: `ProcessedKafkaMessage.java`
- Repository: `ProcessedKafkaMessageRepository.java`
- Service: `IdempotencyService.java`

Used in:

- `VetEventListener.java`
- `VisitCommandListener.java`

This protects against Kafka at-least-once duplicate delivery.

### 8. DLT and retries

Retry/DLT wiring is in `KafkaVisitConfig.java`:

- `DefaultErrorHandler`
- `DeadLetterPublishingRecoverer`
- fixed backoff with 2 retries
- DLT naming: source topic + `.dlt`

DLT topics are created in `topics.sh` and declared as `NewTopic` beans.

### 9. Event-driven integration

The integration flow is:

1. `petclinic-vet` changes a `Vet`.
2. `VetServiceImpl` writes an outbox event.
3. `OutboxRelayScheduler` publishes `petclinic.vet.events`.
4. `petclinic-visit` consumes it in `VetEventListener`.
5. `VetViewProjectionService` updates the local `vet_view` table.

No REST call is required for the main vet existence check.

### 10. Eventual consistency

`petclinic-visit` validates vets through local projection:

- Entity/table: `VetView.java` / `vet_view`
- Projection updater: `VetViewProjectionService.java`
- Direct service validation: `VisitServiceImpl.java`
- Async processor validation: `VisitCommandProcessingService.java`

A newly created vet becomes visible to visit-service after the Kafka event is consumed.

### 11. Projection building

Projection code:

- `VetEventListener.java` receives Kafka messages.
- `VetViewProjectionService.java` applies `vet.created`, `vet.updated`, `vet.deleted`.
- `V2__create_vet_view_table.sql` stores the local read model.

Because `petclinic.vet.events` is compacted, the projection can be rebuilt by replaying the topic.

### 12. Async request processing

Async booking flow:

- REST endpoint: `VisitController#createVisit`
- Request state table: `V4__create_visit_booking_request_table.sql`
- Request entity: `VisitBookingRequest.java`
- Facade: `VisitBookingService.java`
- Producer: `VisitCommandProducer.java`
- Consumer: `VisitCommandListener.java`
- Processor: `VisitCommandProcessingService.java`
- Status endpoint: `GET /api/v1/visits/requests/{requestId}`

`POST /api/v1/visits` returns `202 Accepted` with a `requestId`. The command processor later marks it `SCHEDULED` or `REJECTED`.

