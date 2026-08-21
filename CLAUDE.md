# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Build & Test

Multi-module Maven build (Spring Boot 4.0.1, Java 17). Run Maven from the repo root — it reactor-builds `libraries` then `services`. `common-core` must be installed to the local repo before dependent services can resolve it.

```bash
mvn clean install              # build everything (libraries + services), run all tests
mvn -pl libraries/common-core install   # (re)install the shared library only
mvn -pl services/petclinic-vet test     # test a single module (needs common-core installed)
```

Run a single test class / method:

```bash
mvn -pl services/petclinic-vet test -Dtest=VetMapperTest
mvn -pl services/petclinic-vet test -Dtest=VetMapperTest#methodName
```

Integration/`@SpringBootTest` tests require Docker — they use Testcontainers (Postgres, Kafka, Redis) wired via `TestcontainersConfiguration`.

A Maven wrapper (`mvnw` / `mvnw.cmd`) exists **only inside `services/petclinic-vet/`**, not at the root; the root build uses a system `mvn`.

## Running a service locally

`application.properties` per service is minimal (only `spring.application.name`) — Postgres/Kafka/Redis/Keycloak connection details are expected from the environment or the docker-compose stack, not committed. Two paths:

- **With live containers:** start the infra compose files, then `mvn -pl services/petclinic-vet spring-boot:run`.
- **Self-contained (preferred for dev):** run `TestPetclinicVetApplication` (in `src/test`). It boots the app via `SpringApplication.from(...).with(TestcontainersConfiguration.class)`, so Testcontainers provisions Postgres/Kafka/Redis automatically — no manual infra needed.

Infra compose files live under `infrastructure/` (see `infrastructure/README.md`, written in Russian). Each dependency has its own compose so it can be started independently:

```bash
docker compose -f infrastructure/kafka/docker-compose.yml up -d
docker compose -f infrastructure/redis/docker-compose.yml up -d
docker compose -f infrastructure/compose/docker-compose-full.yml up   # everything (demo only, not prod)
```

## Architecture

Reactor layout: root `pom.xml` (aggregator) → `services` (aggregator) → `petclinic-vet`, `petclinic-visit`; and `libraries` → `common-core`. Every service depends on `common-core` (declared once in `services/pom.xml`, inherited by all service modules).

**`petclinic-vet` is the reference implementation** — a complete, layered CRUD service. `petclinic-visit` is currently an empty scaffold (package folders only). When adding a new service or fleshing out `petclinic-visit`, mirror the vet module's structure.

Request flow in `petclinic-vet` (all under package `org.example.petclinicvet`):

```
VetController (@RestController, /api/v1/vets)
  → VetService (interface) / VetServiceImpl (@Service, @Transactional)
    → VetRepository (Spring Data JPA)  +  VetMapper (MapStruct)
      → Vet (@Entity)  →  Postgres (schema owned by Flyway)
```

Conventions that matter across the codebase:

- **DTO boundary is strict.** Controllers accept `dto/request/*` (`@Valid`) and return `dto/response/*` (`VetResponse`, `ErrorResponse`). Entities never cross the controller boundary. `VetMapper` converts in both directions and does in-place updates via `updateEntity(request, @MappingTarget vet)`.
- **MapStruct is configured project-wide** with `-Amapstruct.defaultComponentModel=spring` (parent `pom.xml`), so mappers are Spring beans. Lombok and the MapStruct processor are both registered as annotation processors in the parent — order matters if you add more.
- **Error handling is centralized** in `GlobalExceptionHandler` (`@RestControllerAdvice`), producing a uniform `ErrorResponse` (timestamp, status, error, message, path). Domain lookups use a `findByIdOrThrow` helper that raises `VetNotFoundException` → 404; bean-validation failures → 400.
- **Entities manage their own audit timestamps** via `@PrePersist`/`@PreUpdate` (`createdAt`/`updatedAt`) — do not set these in the service layer.
- **Schema is migration-owned.** Tables are created by Flyway SQL under `src/main/resources/db/migration` (`V<n>__*.sql`); JPA is not the schema authority. Add a new versioned migration rather than relying on `ddl-auto`.

**Spring Boot 4 starter names differ** from Boot 3 (e.g. `spring-boot-starter-flyway`, `spring-boot-starter-kafka`, `spring-boot-starter-session-data-redis`, and `*-test` variants like `spring-boot-starter-data-jpa-test`). Match existing dependency names in `services/petclinic-vet/pom.xml` when adding starters.

The service is wired for (but does not yet fully exercise) **OAuth2 resource-server security backed by Keycloak** (`infrastructure/keycloak/realm-export.json`), **Kafka** eventing, **Redis**-backed sessions, and **Actuator + Prometheus/Micrometer** metrics.

## Notes

- The Surefire plugin runs with `--add-opens=java.base/java.net=ALL-UNNAMED` (parent `pom.xml`); keep this if tests reflectively touch `java.net`.
- Stray artifacts exist and are not real modules: a top-level `petclinic-vet/` folder (only an `.iml`) and `libraries/src` — ignore them; the buildable code is under `services/` and `libraries/common-core/`.
- Root `README.md` is empty; `infrastructure/README.md` is the substantive doc.
