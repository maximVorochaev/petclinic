# Task: Visit scheduling with status lifecycle

Implement the `petclinic-visit` service end-to-end. A **Visit** is an appointment:
a pet seen by a vet at a scheduled time. The goal is to exercise **every layer**
plus real business logic — not a CRUD passthrough.

Mirror the `petclinic-vet` reference module's conventions: strict DTO boundary,
MapStruct mappers (`componentModel = "spring"`), centralized error handling via
`@RestControllerAdvice` → `ErrorResponse`, Flyway-owned schema (`ddl-auto=validate`),
and entity-managed audit timestamps.

## Domain

`Visit` entity → table `visits` (package `org.example.petclinicvisit`):

| Field | Type | Notes |
|---|---|---|
| `id` | `Long` | identity PK |
| `petId` | `Long` | not null; scalar `BIGINT` — **not** a `@ManyToOne` (pets live in another service/DB). Use wrapper `Long`, not primitive `int`/`long`. |
| `vetId` | `Long` | not null; scalar `BIGINT` — **not** a `@ManyToOne` (vets live in another service/DB). Use wrapper `Long`, not primitive `int`/`long`. |
| `scheduledAt` | `LocalDateTime` | not null |
| `reason` | `String` | not null, <= 255 |
| `status` | `VisitStatus` enum | `SCHEDULED` / `COMPLETED` / `CANCELLED`; `@Enumerated(EnumType.STRING)` |
| `createdAt` / `updatedAt` | `LocalDateTime` | via `@PrePersist`/`@PreUpdate` — **do not** set in the service layer |

## Business rules (the point of the exercise)

- **R1 — no past scheduling.** `scheduledAt` must be in the future.
  Violation → `PastVisitDateException` → **400**.
- **R2 — no vet double-booking.** A vet cannot have two `SCHEDULED` visits at the
  same `scheduledAt`. **Purely local** — answered from this service's own `visits`
  table via a repository existence query; **no call to another service**.
  Violation → `VisitSlotTakenException` → **409**.
- **R3 — status state machine.** Only a `SCHEDULED` visit can be cancelled or
  completed. Any other transition → `InvalidVisitStatusException` → **409**.
  New visits always start `SCHEDULED` (the client never sends status).

> **Note — R2 vs. R0.** R2 only checks the *time slot* and assumes the vet is real;
> it never leaves this service. Verifying that `vetId`/`petId` actually *refer to an
> existing* vet/pet is a **separate, optional** rule (R0) that requires another
> service — see Stretch goals. The core task (R1–R3) needs zero remote calls.

## Endpoints — `/api/v1/visits`

| Method | Path | Body / Result | Rules |
|---|---|---|---|
| `POST` | `/` | `CreateVisitRequest` -> `201 VisitResponse` | R1, R2 |
| `GET` | `/{id}` | `VisitResponse` | 404 if missing |
| `GET` | `/?vetId=&petId=&status=` | `List<VisitResponse>` | filterable |
| `POST` | `/{id}/cancel` | -> `VisitResponse` | R3 |
| `POST` | `/{id}/complete` | -> `VisitResponse` | R3 |

## Layer-by-layer checklist (package `org.example.petclinicvisit`)

1. **`entity/`** — `Visit` + `VisitStatus` enum.
2. **`repository/VisitRepository`** — `JpaRepository<Visit, Long>` with derived
   queries: `existsByVetIdAndScheduledAtAndStatus(...)` (R2) and finder(s) for the
   filtered GET.
3. **`dto/request/`** — `CreateVisitRequest` (record; Bean Validation: `@NotNull`,
   `@Future` on `scheduledAt`, `@NotBlank` + `@Size(max = 255)` on `reason`).
   **No `status` field.**
4. **`dto/response/`** — `VisitResponse`, plus an `ErrorResponse` mirroring vet's.
5. **`mapper/VisitMapper`** — MapStruct: `toEntity`, `toResponse`, `toResponses`.
6. **`service/` + `service/impl/`** — interface + `@Transactional` impl; reads use
   `@Transactional(readOnly = true)`. `findByIdOrThrow` helper -> `VisitNotFoundException`.
   R1/R2/R3 live here.
7. **`controller/VisitController`** — thin; `@Valid @RequestBody`; entities never
   cross the boundary.
8. **`exception/`** — `VisitNotFoundException`, `PastVisitDateException`,
   `VisitSlotTakenException`, `InvalidVisitStatusException` + a `@RestControllerAdvice`
   mapping them to `ErrorResponse` (mirror vet's `GlobalExceptionHandler`; `@Future`
   failure -> 400 via `MethodArgumentNotValidException`).
9. **`db/migration/V1__create_visits_table.sql`** — Flyway owns the schema. Add a
   `UNIQUE (vet_id, scheduled_at)` constraint as a DB-level backstop for R2.

## Tests (Testcontainers, see root CLAUDE.md)

- `VisitMapperTest` — pure unit test of the mapper.
- `@SpringBootTest` with `TestcontainersConfiguration` covering the interesting paths:
  - schedule succeeds (201), status defaults to `SCHEDULED`;
  - past `scheduledAt` -> 400;
  - double-book same vet + slot -> 409;
  - cancel a `SCHEDULED` -> `CANCELLED`; cancel again -> 409;
  - complete a `SCHEDULED` -> `COMPLETED`.

## Acceptance criteria

- All five endpoints behave per the table above, returning the shared
  `ErrorResponse` shape on every failure path (400/404/409).
- Business rules R1–R3 are enforced in the service layer (not only by DB constraints).
- No entity crosses the controller boundary; all conversion goes through `VisitMapper`.
- Schema is created solely by the Flyway migration; `ddl-auto` stays `validate`.
- `mvn -pl services/petclinic-visit test` passes (integration tests require Docker).

## Stretch goals (optional)

- **Reschedule** endpoint (`PUT /{id}`) that re-checks R1 + R2.
- **R0 — referential existence (cross-service).** Verify `vetId` (and/or `petId`)
  actually refers to an existing vet/pet. This is the *only* rule that needs another
  service; distinct from R2. Violation → e.g. `VetNotFoundException` → **404**/**422**.
  Two ways to implement:
  - **Synchronous:** call `petclinic-vet` via `VetClient` (WebClient — the webflux
    starter is already present). Deserialize the response into a **local** client
    DTO you own, e.g. `client/dto/VetResponseDto.java` — do **not** import the vet
    service's `VetResponse` class (keeps the services decoupled; acts as an
    anti-corruption layer). Use it transiently to check existence; persist only
    `vetId`.
  - **Event-driven:** consume `vet-created` / `vet-deleted` Kafka topics into a
    local read-model (`entity/VetView`) and validate against that — no runtime
    dependency, eventually consistent.
