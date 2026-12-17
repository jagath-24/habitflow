# Implementation Task List

## Phase 1 — Foundation

- [x] Initialize managed project and confirm visual direction.
- [x] Write product requirements, architecture/design, and this task list.
- [ ] Create repository layout, environment templates, Docker Compose, and README.
- [ ] Configure frontend Vite/TypeScript and backend Maven/Java 21 builds.

## Phase 2 — Backend core

- [ ] Add Flyway migration for users, habits, and habit_logs with indexes and the unique habit/date constraint.
- [ ] Implement entities, repositories, DTOs, validation, and global exception handling.
- [ ] Implement JWT registration, login, current-user lookup, password hashing, and request authentication.
- [ ] Implement habit CRUD, archive behavior, and ownership checks.
- [ ] Implement date-safe log upsert for today and past dates.
- [ ] Implement SQL-aggregated month/year stats and streak summary.
- [ ] Add unit tests for completion percentage and streak rules.

## Phase 3 — Frontend

- [ ] Implement auth screens and token persistence.
- [ ] Implement responsive dashboard shell, dark mode, timezone-aware date navigation, and error/loading states.
- [ ] Implement habit creation/edit/archive and one-tap log toggles.
- [ ] Implement Recharts monthly and yearly views plus the heatmap.
- [ ] Connect all UI states to the real API.

## Phase 4 — Delivery and verification

- [ ] Add Dockerfiles and Compose health checks.
- [ ] Run backend tests, frontend typecheck/build, and targeted HTTP checks.
- [ ] Configure the managed dev command and verify Preview readiness.
- [ ] Review the implementation against requirements and save a checkpoint on `main`.
