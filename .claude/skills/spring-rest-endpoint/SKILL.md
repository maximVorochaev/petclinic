---
name: spring-rest-endpoint
description: >
  Adding a new REST endpoint (or a full controller-service-repository slice)
  to a Java Spring Boot application, matching the conventions already used
  elsewhere in the same codebase rather than a generic textbook pattern.
  Trigger whenever the user asks to add, create, or wire up an endpoint,
  route, controller method, or API action in a Spring project — including
  phrasing like "add a GET for X", "expose an endpoint to do Y", or "wire up
  the /foo/bar route" — even if they don't say "Spring" or "controller"
  explicitly, as long as the project is clearly Spring Boot (pom.xml/
  build.gradle with spring-boot-starter, @SpringBootApplication present).
---

# Spring REST Endpoint

Generate new REST endpoints that fit the existing codebase's conventions,
not a generic default. Never invent a style from scratch if the project
already has one to copy.

## Workflow

1. **Find a reference controller.** Search the project for an existing
   `@RestController` (or `@Controller` with `@ResponseBody`) that handles a
   similar resource. Read it fully before writing anything — it defines the
   pattern to follow: package layout, annotation style, whether it returns
   entities or DTOs, how errors are handled, how it talks to the service
   layer.
2. **Match, don't improvise, on these specifically:**
   - Does the project return JPA entities directly, or map to a DTO/record
     first? Follow whatever's already there — don't introduce DTOs into a
     project that returns entities, or vice versa.
   - Response wrapping: bare object vs `ResponseEntity<T>` vs a custom
     envelope type. Copy the existing pattern exactly.
   - Validation style: `@Valid` + `@NotNull`/`@Size` on request bodies if
     that's the existing pattern; don't add manual `if (x == null)` checks
     if the codebase uses bean validation elsewhere.
   - Exception handling: if there's a `@ControllerAdvice` /
     `@ExceptionHandler` already, throw the same exception types it handles
     rather than writing ad-hoc try/catch in the controller.
   - Layering: controller calls service, service calls repository — never
     have the controller call the repository directly if the project
     maintains a service layer elsewhere.
3. **Write the full slice, not just the controller method**, unless the
   user only asked for the endpoint and the service/repository already
   exist:
   - Controller method with the correct `@GetMapping`/`@PostMapping`/etc.,
     matching path-variable and request-param style already in use
   - Service method (interface + impl if the project splits them; a single
     class if it doesn't)
   - Repository method if a new query is needed (prefer a derived query
     method name over `@Query` unless the existing repository already uses
     `@Query` for similar cases)
4. **Match HTTP semantics to the verb:** GET is side-effect-free and
   returns 200/404, POST returns 201 with a `Location` header if the project
   does that elsewhere (check first), PUT/PATCH return 200/204 per what's
   already established, DELETE returns 204/404. Don't default to 200 for
   everything.
5. **Stop and ask** only if there's no comparable existing controller to
   pattern-match against (e.g., this is the very first endpoint in the
   project) — in that case, ask whether to use entities or DTOs and which
   response-wrapping style, rather than silently picking one.

## What not to do

- Don't add a new dependency (e.g. MapStruct, a validation library) to solve
  a one-endpoint problem if the project doesn't already use it — flag the
  option instead of silently introducing it.
- Don't write the controller method inline without also checking whether
  the corresponding service/repository methods already exist — search
  first, only add what's missing.
- Don't invent a response envelope (`{ "data": ..., "meta": ... }`) unless
  that's already the project's established shape.
