# Project context (for AI assistants and new contributors)

This file is the living source of truth for where this project stands. Read this
before making changes. Update it at the end of every milestone.

## What this project is

Smart University Career Tracker — a SaaS-style platform (not a CRUD student project)
helping university students manage internship/graduate/part-time job applications,
coding practice, study planning, resumes, interview prep, a unified calendar, career
analytics, notifications, and AI-powered career insights.

The developer is a 3rd-year Software Engineering student building this as a
resume-quality portfolio project, working with an AI acting as tech lead/mentor.
Every milestone is small (2-4 hrs), reviewed, and committed individually — nothing is
built in one giant pass.

## Architectural decisions (and why)

- **Modular monolith, not microservices.** Microservices add operational overhead
  (service discovery, distributed tracing, network failure handling) not justified at
  this scale. A cleanly modularized monolith is easier to reason about and still
  demonstrates good judgment to reviewers. Modules can be extracted into services
  later if a real scaling reason emerges.
- **Package-by-feature, not package-by-layer.** Backend code lives under
  `com.sutracker.modules.<feature>/{controller,service,repository,dto,entity,mapper}`
  rather than top-level `controllers/`, `services/`, `repositories/` folders. Changing
  one feature touches one folder, and each module is a clean extraction candidate.
- **One `JobApplication` entity with a `type` enum** (INTERNSHIP / GRADUATE /
  PART_TIME) instead of three near-duplicate tables/entities for internship, graduate,
  and part-time applications — they share the same shape, so this follows DRY and
  keeps cross-type analytics trivial.
- **Monorepo.** `/backend` and `/frontend` in one repo — simpler for a solo developer,
  one PR can span both sides, single commit history.
- **JWT auth: short-lived access token (15 min, memory-held on frontend, never
  localStorage) + rotating refresh token (7 days, hashed in Postgres, delivered via
  httpOnly/Secure/SameSite=Strict cookie).** LocalStorage is readable by any injected
  script, so an XSS bug becomes full account takeover — this is why the access token
  never touches storage. The refresh token is hashed at rest so a DB leak doesn't hand
  out usable tokens, and rotation limits the blast radius of a stolen refresh token to
  one use.
- **AI career insights powered by the Claude API**, behind a swappable
  `AiInsightsProvider`-style interface (to be introduced in the milestone that builds
  this module).
- **Config via environment variables (12-factor style), one `application.yml`.**
  `DB_HOST`/`REDIS_HOST` etc. default to `localhost` for local `./gradlew bootRun` and
  CI, and are overridden to Docker service names (`db`, `redis`) inside
  `docker-compose.yml`. Avoids maintaining separate `application-dev.yml` /
  `application-docker.yml` profile files for something env vars already solve.
- **`spring.jpa.open-in-view: false`** — deliberately disables the Open Session In
  View pattern. OSIV keeps a Hibernate session open for the whole request so lazy
  associations can be fetched from views/serializers, which hides N+1 queries and
  couples the transaction boundary to the web layer. Fetching must be explicit in the
  service layer instead.
- **Deployment target: AWS ECS Fargate + RDS Postgres + ElastiCache Redis + S3 +
  CloudFront**, deliberately scheduled as one of the *last* milestones so infrastructure
  debugging doesn't compete with feature work early on.
- **UUID primary keys, not auto-increment integers.** Every entity extends
  `BaseEntity`, which generates a `UUID` via JPA's `GenerationType.UUID` (application-
  side, no DB extension needed). Sequential integer IDs let a client enumerate other
  users' resources by incrementing an ID in the URL; UUIDs remove that as a viable
  attack path even before authorization checks are added per-endpoint.
- **`User` (JPA entity) is kept separate from `UserPrincipal` (implements Spring
  Security's `UserDetails`).** The domain entity has no framework dependency;
  `UserPrincipal` wraps it only where Spring Security needs it. Keeps the entity
  reusable if the auth mechanism ever changes.
- **`GlobalExceptionHandler` extends `ResponseEntityExceptionHandler`** rather than
  just catching bare `Exception`. Spring MVC throws specific exceptions for things
  like an unmatched route (`NoResourceFoundException` → 404) or a wrong HTTP verb
  (`HttpRequestMethodNotSupportedException` → 405); catching only `Exception` would
  swallow those and turn every one of them into a misleading 500. Extending the base
  class keeps Spring's correct status-code resolution while still reshaping every
  response into one consistent `ApiErrorResponse` body.

## Tech stack (confirmed versions as scaffolded — Spring Boot 4 / Jackson 3 are new
enough that several defaults differ from older tutorials; noted below where it bit us)

- Backend: Java 21, Spring Boot 4.1.0, Gradle (Groovy DSL, wrapper committed)
- Key backend deps: spring-boot-starter-{webmvc,data-jpa,data-redis,security,
  validation,actuator,flyway}, flyway-database-postgresql, springdoc-openapi-starter-
  webmvc-ui 2.8.6, jjwt 0.12.6, postgresql driver, lombok
- **Jackson 3, not Jackson 2.** Spring Boot 4 defaults to Jackson 3, whose Maven group
  moved from `com.fasterxml.jackson.core` to `tools.jackson.core` — `ObjectMapper` is
  now `tools.jackson.databind.ObjectMapper`. Autowiring the old `com.fasterxml...`
  class fails to resolve a bean even though a same-named class still exists
  transitively (pulled in by libraries like jjwt that haven't moved to Jackson 3 yet).
- **Flyway needs `spring-boot-starter-flyway` explicitly** — in Boot 4's split-starter
  model, `flyway-core` alone is not enough to get `FlywayAutoConfiguration`; it now
  ships in its own starter module rather than bundled into `spring-boot-autoconfigure`.
- **`@AutoConfigureMockMvc` moved** to
  `org.springframework.boot.webmvc.test.autoconfigure` (was
  `org.springframework.boot.test.autoconfigure.web.servlet`).
- **`org.springframework.lang.NonNull`/`@Nullable` are deprecated** in Spring
  Framework 7 in favor of JSpecify (`org.jspecify.annotations`).
- Frontend: React 19.2, TypeScript **6.0.3** (pinned down from the default 7.x —
  `typescript-eslint` doesn't support TS 7 yet; its peer dependency caps at `<6.1.0`),
  Vite 8, Tailwind CSS 4 (via `@tailwindcss/vite`, no separate PostCSS/tailwind.config
  — Tailwind 4 is CSS-first, see `src/index.css`), React Router 7, TanStack React
  Query 5, Axios
- DB: PostgreSQL 16 (Docker image `postgres:16-alpine`)
- Cache: Redis 7 (Docker image `redis:7-alpine`)

## Domain model (planned — not all built yet)

| Module | Responsibility | Status |
|---|---|---|
| auth | Registration, login, JWT issuance, refresh/revoke | Register + login done (M1); refresh/revoke in M2 |
| user | Profile, university, degree, graduation year | `User` entity + repository done (M1); profile endpoints in M3 |
| application | Job applications (internship/grad/part-time), status history | Not started (M4-M5) |
| codingpractice | Problems solved, platform, difficulty, tags, time spent | Not started (M6) |
| studyplan | Study plans and tasks | Not started (M7) |
| resume | Resume versions, S3-backed file storage | Not started (M8) |
| interview | Question bank, scheduled interviews, confidence tracking | Not started (M9) |
| calendar | Unified view aggregating deadlines/interviews/tasks | Not started (M10) |
| analytics | Read-only aggregation queries, Redis-cached | Not started (M12) |
| notification | In-app reminders | Not started (M11) |
| aiinsights | Resume feedback & skill-gap suggestions via Claude API | Not started (M13) |

## Database

Flyway-managed, `spring.jpa.hibernate.ddl-auto: none` — Hibernate never touches
schema, migrations are the only source of truth.

- `V1__create_users_table.sql` — `users` table: `id UUID PRIMARY KEY` (app-generated,
  see `BaseEntity`), `email` (unique), `password_hash`, `full_name`, `university`,
  `degree`, `graduation_year`, `created_at`/`updated_at` (defaulted at the DB level,
  also populated via JPA auditing — `@EnableJpaAuditing` in `JpaAuditingConfig`).

## REST API

Versioned under `/api/v1`. Every error — ours or Spring's — returns the same shape:
`{ timestamp, status, error, message, path }` (see `ApiErrorResponse` /
`GlobalExceptionHandler`).

| Method | Path | Auth | Notes |
|---|---|---|---|
| POST | `/api/v1/auth/register` | none | 201 + `AuthResponse` (access token, user summary). 409 on duplicate email, 400 on validation failure. |
| POST | `/api/v1/auth/login` | none | 200 + `AuthResponse`. 401 (generic "Invalid email or password" — no user-enumeration leak) on bad credentials. |

All other paths require `Authorization: Bearer <token>`; unauthenticated requests to
them return 401 via `RestAuthenticationEntryPoint`. There are no protected resource
endpoints yet (M1 is auth only) — every current backend response was verified by hand
with `curl` against the containerized app, not just the test suite. Swagger UI is live
at `/swagger-ui.html`, OpenAPI JSON at `/api-docs`. A Postman collection covering the
same requests lives at `docs/postman/smart-university-tracker.postman_collection.json`.

## What's done

### M0 — Repo scaffolding (this milestone)
- Monorepo structure: `backend/`, `frontend/`, `docs/`, `.github/workflows/`
- Backend: Spring Boot 4.1.0 project generated via Spring Initializr (Java 21,
  Gradle wrapper), `application.yml` with env-var-driven config, Dockerfile
  (multi-stage: `eclipse-temurin:21-jdk` build → `eclipse-temurin:21-jre-alpine`
  runtime, non-root user, actuator-based `HEALTHCHECK`)
- Frontend: Vite + React 19 + TypeScript 7 + Tailwind 4 skeleton, ESLint flat config,
  dev-mode Dockerfile (production/nginx image deferred to the deployment milestone)
- `docker-compose.yml`: `db` (Postgres 16), `redis` (Redis 7), `backend`, `frontend`,
  with health-checked service dependencies
- GitHub Actions CI (`.github/workflows/ci.yml`): backend job spins up Postgres +
  Redis as service containers and runs `./gradlew build`; frontend job runs
  `npm install`, `lint`, and `build`
- `.env.example`, root `.gitignore`, `README.md`, this file

No business logic, no entities, no endpoints — pure infrastructure. Verified: backend
Gradle build compiles and the context-load test passes against a live
Postgres/Redis; frontend `npm run build` type-checks and builds cleanly. Docker image
builds validated locally. Pushed to GitHub, CI green on GitHub's own infrastructure.

### M1 — User entity + registration/login + JWT issuance
- `common/entity/BaseEntity`: shared `id`/`createdAt`/`updatedAt` via
  `@MappedSuperclass` + JPA auditing, `@SuperBuilder` so subclasses (and tests) get a
  full builder including inherited fields
- `common/exception`: `ApiException` (abstract, carries an `HttpStatus`),
  `GlobalExceptionHandler` (extends `ResponseEntityExceptionHandler` — see
  architectural decisions above)
- `modules/user`: `User` entity, `UserRepository` (`findByEmail`, `existsByEmail`)
- `modules/auth`: `RegisterRequest`/`LoginRequest`/`AuthResponse` DTOs (validated
  records), `EmailAlreadyExistsException`, `AuthService`/`AuthServiceImpl`,
  `AuthController` — `POST /register`, `POST /login`
- `security`: `UserPrincipal` (wraps `User` for Spring Security),
  `CustomUserDetailsService`, `JwtService` (jjwt 0.12, HS256, 15 min access token —
  see auth flow decision above), `JwtAuthenticationFilter` (validates
  `Authorization: Bearer` header per request, stateless — no session),
  `RestAuthenticationEntryPoint` (401 + `ApiErrorResponse` for unauthenticated
  requests, replacing Spring Security's default empty 403)
- `config`: `SecurityConfig` (stateless sessions, BCrypt, CORS reading
  `CORS_ALLOWED_ORIGINS`, permits `/api/v1/auth/**` + Swagger + `/actuator/health`,
  everything else requires a valid JWT), `JpaAuditingConfig`
- `V1__create_users_table.sql`
- Tests: `JwtServiceTest` (unit, no Spring context), `AuthServiceImplTest` (Mockito),
  `AuthControllerIntegrationTest` (`@SpringBootTest` + `MockMvc`, real Postgres/Redis
  — register→login happy path, duplicate email, invalid payload, wrong password)
- `docs/postman/smart-university-tracker.postman_collection.json`

Verified beyond the test suite: rebuilt the Docker image and hand-curled the running
container — register (201), duplicate register (409), login (200), wrong password
(401), unauthenticated request to a protected path (401, not Spring's default bare
403), request to a genuinely unmatched route (404, not 500), wrong HTTP verb on a
real route (405), validation failure (400). Also confirmed via `psql` that Flyway
created exactly the expected schema, and that Swagger correctly lists both endpoints.

Refresh token rotation and logout are deliberately deferred to M2 — M1 stays reviewable
in one sitting.

## What's next

**M2 — Refresh token rotation, logout, and hardening the auth module.** Add a
`refresh_tokens` table (hashed tokens, DB-backed so they're revocable — unlike bare
JWTs), `POST /api/v1/auth/refresh` (rotates the token), `POST /api/v1/auth/logout`
(deletes the stored token), refresh token delivered as an httpOnly/Secure/SameSite
cookie per the auth-flow design decision above.

## Interview-relevant concepts introduced so far

- Modular monolith vs. microservices tradeoffs
- Package-by-feature vs. package-by-layer
- 12-factor config (environment-driven, no hardcoded profiles)
- Open Session In View anti-pattern and why it's disabled
- Multi-stage Docker builds and running containers as a non-root user
- CI service containers for integration-style tests (real Postgres/Redis in CI, not
  mocks or H2 — avoids the "tests pass, prod migration fails" class of bug)
- UUID vs. auto-increment primary keys, and the IDOR risk sequential IDs create
- Separating a JPA entity from the framework-specific principal that wraps it
  (`User` vs. `UserPrincipal`) instead of implementing `UserDetails` directly on the
  entity
- Stateless JWT auth: why the access token never touches `localStorage`, why the
  filter is `OncePerRequestFilter`-based and checked before `UsernamePasswordAuthenticationFilter`
- Extending `ResponseEntityExceptionHandler` instead of catching bare `Exception`, so
  framework-thrown exceptions (404/405/415) keep correct status codes
- BCrypt password hashing via `DaoAuthenticationProvider`, and why login failures
  return one generic message regardless of whether the email or the password was
  wrong (prevents user enumeration)
- Flyway vs. `hibernate.ddl-auto` — migrations as the single source of truth for
  schema, never letting Hibernate auto-generate DDL outside local prototyping
- Reading framework release notes matters: Spring Boot 4's split-starter model moved
  MockMvc test support and Flyway autoconfiguration into their own modules, and Boot 4
  itself defaults to Jackson 3 — none of this is discoverable from older tutorials,
  only from actually building and reading the failure
