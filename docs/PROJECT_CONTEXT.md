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

## Tech stack (confirmed versions as scaffolded)

- Backend: Java 21, Spring Boot 4.1.0, Gradle (Groovy DSL, wrapper committed)
- Key backend deps: spring-boot-starter-{webmvc,data-jpa,data-redis,security,
  validation,actuator}, springdoc-openapi-starter-webmvc-ui 2.8.6, jjwt 0.12.6,
  postgresql driver, lombok
- Frontend: React 19.2, TypeScript 7, Vite 8, Tailwind CSS 4 (via `@tailwindcss/vite`,
  no separate PostCSS/tailwind.config — Tailwind 4 is CSS-first, see `src/index.css`),
  React Router 7, TanStack React Query 5, Axios
- DB: PostgreSQL 16 (Docker image `postgres:16-alpine`)
- Cache: Redis 7 (Docker image `redis:7-alpine`)

## Domain model (planned — not all built yet)

| Module | Responsibility | Status |
|---|---|---|
| auth | Registration, login, JWT issuance, refresh/revoke | Not started (M1) |
| user | Profile, university, degree, graduation year | Not started (M3) |
| application | Job applications (internship/grad/part-time), status history | Not started (M4-M5) |
| codingpractice | Problems solved, platform, difficulty, tags, time spent | Not started (M6) |
| studyplan | Study plans and tasks | Not started (M7) |
| resume | Resume versions, S3-backed file storage | Not started (M8) |
| interview | Question bank, scheduled interviews, confidence tracking | Not started (M9) |
| calendar | Unified view aggregating deadlines/interviews/tasks | Not started (M10) |
| analytics | Read-only aggregation queries, Redis-cached | Not started (M12) |
| notification | In-app reminders | Not started (M11) |
| aiinsights | Resume feedback & skill-gap suggestions via Claude API | Not started (M13) |

No entity classes exist yet — `com.sutracker` currently contains only the Spring Boot
bootstrap class. The first entity (`User`) and first Flyway migration land in M1.

## Database

No migrations yet. **Flyway will be introduced in M1**, alongside the first entity
(`users` table) — it wasn't added in M0 because there was nothing yet to migrate.
`spring.jpa.hibernate.ddl-auto` is set to `none`.

## REST API

No endpoints exist yet. Planned shape (versioned under `/api/v1`, consistent error
body `{ timestamp, status, error, message, path }` from one `@RestControllerAdvice`,
paginated list endpoints) — see `README.md` section links / architecture chat log for
the representative endpoint list. Full contract will be documented here as each
module's milestone lands.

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
builds validated locally.

## What's next

**M1 — User entity + registration/login + JWT issuance.** Introduces Flyway, the
first migration, `User` entity, `auth` module (register/login endpoints), password
hashing (BCrypt), JWT access token issuance. Refresh token rotation and logout are
deliberately deferred to M2 to keep M1 reviewable in one sitting.

## Interview-relevant concepts introduced so far

- Modular monolith vs. microservices tradeoffs
- Package-by-feature vs. package-by-layer
- 12-factor config (environment-driven, no hardcoded profiles)
- Open Session In View anti-pattern and why it's disabled
- Multi-stage Docker builds and running containers as a non-root user
- CI service containers for integration-style tests (real Postgres/Redis in CI, not
  mocks or H2 — avoids the "tests pass, prod migration fails" class of bug)
