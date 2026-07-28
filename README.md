# Smart University Career Tracker

A SaaS-style platform for university students to manage internship/graduate/part-time
applications, coding practice, study planning, resumes, interview prep, a unified
calendar, career analytics, notifications, and AI-powered career insights.

## Tech stack

| Layer | Technology |
|---|---|
| Frontend | React 19, TypeScript, TailwindCSS 4, React Query, React Router, Axios |
| Backend | Java 21, Spring Boot 4, Spring Security, Spring Data JPA, JWT |
| Database | PostgreSQL |
| Cache | Redis |
| Storage | AWS S3 |
| AI insights | Claude API (Anthropic) |
| Docs | Swagger / OpenAPI |
| Testing | JUnit, Mockito, Postman |
| Deployment | Docker, GitHub Actions, AWS (ECS Fargate, RDS, ElastiCache) |

## Architecture

Modular monolith (package-by-feature), not microservices — see
[`docs/PROJECT_CONTEXT.md`](docs/PROJECT_CONTEXT.md) for the full design rationale,
domain model, API contract, and milestone log.

## Running locally

Requires Docker Desktop. No local Java or Node install needed — everything runs in
containers.

```bash
cp .env.example .env   # fill in local secrets
docker compose up --build
```

- Backend: http://localhost:8080 (Swagger UI at `/swagger-ui.html`)
- Frontend: http://localhost:5173
- Postgres: localhost:5432
- Redis: localhost:6379

## Development status

This project is being built milestone by milestone. See
[`docs/PROJECT_CONTEXT.md`](docs/PROJECT_CONTEXT.md) for what's done and what's next.

A Postman collection for manually exercising the API lives at
[`docs/postman/smart-university-tracker.postman_collection.json`](docs/postman/smart-university-tracker.postman_collection.json).

## Project structure

```
backend/    Spring Boot API (package-by-feature under com.sutracker)
frontend/   React + TypeScript SPA
docs/       Architecture and living project context docs
```
