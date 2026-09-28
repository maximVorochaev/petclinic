# Task: Kafka-based integration for vet/visit workflows

Implement a Kafka-driven integration for the `petclinic-vet` and `petclinic-visit` services. The goal is to exercise the most important Kafka concepts in a realistic domain scenario:

- message serialization and versioning;
- message keys and partitioning;
- consumer groups and horizontal scaling;
- batching on producer and consumer side;
- retries, idempotency, dead-letter handling, and recovery;
- stream processing / projection building.

The task should evolve the existing synchronous integration into an event-driven one, while keeping the same overall domain: vets, visits, and visit booking.

The codebase already contains Kafka dependencies in both service POMs:
- `services/petclinic-vet/pom.xml`
- `services/petclinic-visit/pom.xml`

and the visit service already contains a synchronous vet lookup client:
- `services/petclinic-visit/src/main/java/org/example/petclinicvisit/client/VetClient.java`

This task replaces or complements that synchronous dependency with Kafka-based integration.

---

## Goal

Build a small event-driven ecosystem around these domain capabilities:

1. `petclinic-vet` publishes vet lifecycle events.
2. `petclinic-visit` consumes those events and maintains a local read model of available vets.
3. Visit booking is processed asynchronously through Kafka commands.
4. Separate consumers handle notifications and analytics.
5. The system remains safe under retries, duplicate deliveries, consumer restarts, and rebalances.

---

## Suggested service layout

### Existing services

- `petclinic-vet`
- `petclinic-visit`

### Optional additional services

- `petclinic-notification`
- `petclinic-analytics`

You may implement these as separate modules or keep them as separate packages inside existing services if you want a smaller scope.

---

## Domain

### Vet lifecycle events

`petclinic-vet` is the source of truth for vets.

It publishes the following events:

- `VetCreated`
- `VetUpdated`
- `VetDeleted`

These events should be used by downstream consumers to build a local projection.

### Visit booking workflow

Instead of creating visits purely synchronously, the API should accept a booking request, publish a Kafka command, and let a consumer process it.

The booking processor should:

- validate the vet against a local projection;
- validate business rules;
- create a visit or reject the command;
- publish the outcome as a domain event.

---

## Business rules

### R1 — Vet projection must be eventually consistent

`petclinic-visit` must maintain a local read model of vets from Kafka events.

This projection must be used for vet existence checks instead of calling the vet service synchronously.

Violation / missing vet → `VetNotFoundException` or equivalent application error.

### R2 — Booking is command-driven

Visit creation must be represented as a Kafka command.

The API layer should publish a booking command and return an accepted response or a request id, depending on the chosen design.

### R3 — Only one active booking per vet and timeslot

A vet cannot have two active scheduled visits for the same time slot.

This rule must be enforced in the booking processor and backed by a database constraint.

### R4 — Message processing must be idempotent

Duplicate deliveries must not create duplicate visits or duplicate notifications.

### R5 — Failed messages must be recoverable

Retries, dead-letter topics, and replayability should be implemented for non-transient failures.

---

## Kafka concepts that must be covered

### 1. Serialization

Define a stable event/command format.

Recommended approach:

- JSON payloads with Jackson
- envelope fields:
    - `eventId` / `commandId`
    - `eventType` / `commandType`
    - `eventVersion` / `commandVersion`
    - `occurredAt`
    - `correlationId`
    - `payload`

Example envelope:

```json
{
  "eventId": "0d347a80-8b6d-4d70-9d43-0c4d1c1ab123",
  "eventType": "vet.created",
  "eventVersion": 1,
  "occurredAt": "2026-09-28T12:00:00Z",
  "correlationId": "req-8f2e...",
  "payload": {
    "vetId": 12,
    "firstName": "Anna",
    "lastName": "Ivanova",
    "specialty": "Dentistry"
  }
}
