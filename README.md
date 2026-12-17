# Habitflow — Daily Habit Tracker

Habitflow is a full-stack daily habit tracker designed around the Asia/Kolkata calendar. It combines a Spring Boot 3 / Java 21 API, MySQL 8, Flyway migrations, JWT authentication, and a mobile-first React/Vite dashboard with Recharts analytics.

## What is included

The application supports account registration and login, habit creation and editing, archive-with-history behavior, date-specific done/undone logs for today and past dates, current and longest streaks, a monthly completion bar chart, a yearly monthly completion chart, a daily heatmap, dark mode, and clear loading/empty/error states.

The backend is organized into controllers, services, repositories, DTOs, security, validation, and a global exception handler. The database contains `users`, `habits`, and `habit_logs`; the latter has a unique `(habit_id, log_date)` constraint. Month and year stats are calculated with MySQL 8 calendar CTEs and aggregate joins rather than in the browser.

## Run with Docker Compose

1. Copy `.env.example` to `.env` and replace the passwords and JWT secret.
2. Start the full stack:

```bash
docker compose up --build
```

3. Open `http://localhost:3000`.

The first startup creates the MySQL schema through Flyway. The API is available at `http://localhost:8080`, with unauthenticated health at `/actuator/health`. Stop the stack with `docker compose down`; add `-v` only when you intentionally want to delete the MySQL volume.

## Run locally without Docker

### Backend

Requirements: Java 21, Maven 3.9+, and a running MySQL 8 database. Create a database and user matching the environment variables, then run:

```bash
cd backend
export DB_URL='jdbc:mysql://localhost:3306/habitflow?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Kolkata'
export DB_USERNAME=habitflow
export DB_PASSWORD=habitflow
export JWT_SECRET='replace-with-at-least-32-random-characters'
mvn spring-boot:run
```

Flyway runs automatically and JPA validates the migrated schema. The API listens on port 8080 by default.

### Frontend

Requirements: Node 22 and pnpm 11+.

```bash
cd frontend
pnpm install
pnpm dev
```

Vite runs on port 3000 and proxies `/api` to `http://localhost:8080`. Override the API origin with `VITE_API_BASE_URL` when needed.

## Verification

Backend unit tests cover completion percentage rounding, empty routines, current streak reset, longest streaks, and consecutive-day boundaries:

```bash
cd backend
mvn test
```

Frontend typecheck and production build:

```bash
cd frontend
pnpm typecheck
pnpm build
```

## API overview

Authentication endpoints are public:

- `POST /api/auth/register` with `{ "name", "email", "password" }`
- `POST /api/auth/login` with `{ "email", "password" }`
- `GET /api/auth/me`

Authenticated habit endpoints use `Authorization: Bearer <token>`:

- `GET /api/habits?date=YYYY-MM-DD`
- `POST /api/habits` with `{ "name", "description", "color" }`
- `PUT /api/habits/{id}` with the same body
- `PATCH /api/habits/{id}/archive`
- `PUT /api/habits/{id}/logs/{date}` with `{ "completed": true|false }`

Statistics endpoints are:

- `GET /api/stats/month?year=YYYY&month=MM`
- `GET /api/stats/year?year=YYYY`
- `GET /api/stats/summary`

Future dates are rejected for logs. A habit is applicable on a date when it was created on or before that date and was not archived before that date. A completed day requires every applicable habit to have a completed log; days with no applicable habits are 0% and do not extend a streak.

## Project documents

- `requirements.md` records the product and delivery requirements.
- `architecture.md` records the system architecture and Midnight Momentum design system.
- `TASKS.md` records the implementation plan and milestone status.
