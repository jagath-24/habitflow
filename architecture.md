# Daily Habit Tracker Architecture and Design

## System architecture

The repository is a two-part application:

- `backend/`: Spring Boot 3, Java 21, Maven, Spring Web, Spring Security, Spring Data JPA, JDBC template for aggregate statistics, MySQL 8, Flyway, JJWT, and JUnit.
- `frontend/`: React 18, Vite, TypeScript, Recharts, Lucide React, and a small fetch-based API client.

The browser calls `/api/*` routes. Vite proxies those routes to the Spring Boot server during development. In Docker, the frontend is built into static files served by Nginx and `/api` is proxied to the backend container. The database is the system of record; JWT is stateless and carries the authenticated user id.

## Backend structure

`config` owns security, Jackson timezone, CORS, and application properties. `security` owns JWT creation and request filtering. `auth`, `habit`, and `stats` each follow controller → service → repository boundaries with request/response DTOs. `common` owns domain exceptions, validation error payloads, and the global exception handler. Flyway owns schema creation and indexes.

JPA manages users, habits, and logs. A JDBC repository owns month/year aggregate SQL so completion denominators, missing logs, archive cutoffs, and calendar expansion are computed by MySQL 8 rather than by the client. Pure `StreakCalculator` and `CompletionCalculator` classes keep the business rules testable without a database.

## Data model

- `users`: id, name, normalized email, BCrypt password hash, created timestamp.
- `habits`: id, user id, name, description, color, created date, archive date, created timestamp, updated timestamp.
- `habit_logs`: id, habit id, log date, completed flag, created/updated timestamps, and a unique `(habit_id, log_date)` constraint.

A habit is applicable for a date when `created_date <= date` and `archive_date IS NULL OR archive_date > date`. This preserves historical data while removing archived habits from the routine on and after the archive date.

## API surface

- `POST /api/auth/register`
- `POST /api/auth/login`
- `GET /api/auth/me`
- `GET /api/habits`
- `POST /api/habits`
- `PUT /api/habits/{id}`
- `PATCH /api/habits/{id}/archive`
- `PUT /api/habits/{id}/logs/{date}`
- `GET /api/stats/month?year=YYYY&month=MM`
- `GET /api/stats/year?year=YYYY`
- `GET /api/stats/summary`

All non-auth routes require `Authorization: Bearer <jwt>`. Request validation returns a stable JSON error envelope.

## Frontend information architecture

The app has an auth gate and an authenticated dashboard. The dashboard is a vertical mobile-first command center:

1. header with wordmark, timezone label, theme toggle, and logout;
2. streak cards;
3. date navigator and daily completion ring/progress;
4. active habit list with one-tap toggles and edit/archive controls;
5. monthly bar chart;
6. yearly monthly chart and heatmap;
7. add/edit habit modal.

The API client attaches the JWT, redirects to login on 401, and keeps server state local to the page. Charts are loaded from dedicated endpoints so the UI remains responsive and the backend owns aggregation.

## Midnight Momentum visual system

### Design movement

Midnight Momentum is a focused dark productivity dashboard: calm, data-dense, and tactile rather than gamified.

### Core principles

- Make today’s next action obvious.
- Use teal as earned progress, not decoration.
- Keep history legible at a glance through compact visual summaries.
- Make every state reversible and explainable.

### Color philosophy

Deep navy and slate create a quiet evening workspace. Electric teal represents completed effort and forward motion. Muted blue-gray text preserves hierarchy without harsh white contrast. Amber is reserved for streak milestones and warnings.

Primary surfaces: `#0B1120`, `#111827`, `#172033`, and `#1E293B`. Text: `#F8FAFC`, `#CBD5E1`, and `#94A3B8`. Signature teal: `#2DD4BF`. Supporting cyan: `#38BDF8`. Streak amber: `#FBBF24`. Danger: `#FB7185`.

### Layout paradigm

A vertical command center with a persistent top rail and stacked full-width panels. On large screens, analytics becomes a side rail beside the daily routine, but the primary flow still reads top-to-bottom: orient → act → review.

### Signature elements

- A slim teal progress rail and soft teal glow around completed controls.
- Compact statistic cards with a tiny uppercase label, a strong numeral, and a contextual delta.
- The heatmap uses rounded cells with a 5-step navy-to-teal scale, preserving a calm dashboard feel.

### Interaction philosophy

Interactions should feel immediate and low-friction. Tapping a habit toggles it optimistically and gives a small scale/glow response. Destructive or archival actions use a deliberate secondary action and clear confirmation. Validation appears beside the field; errors never disappear without an explanation.

### Animation

Use 160–220ms ease-out transitions for color, opacity, and transform. Completed habit rows may animate a subtle 0.98 → 1 scale and glow. Panels enter with a short upward fade only on first load. Avoid looping motion and avoid animating chart geometry after every toggle.

### Typography system

Use Inter throughout. Uppercase metadata uses 10–11px with 0.12em tracking. Page title uses a tight 28–34px weight 700. Panel titles use 15–17px weight 650. Body text is 13–15px with relaxed line height. Numbers in stat cards use 24–32px weight 750 with tabular numerals.

### Brand essence

A quiet command center for building routines that survive real life. Personality: focused, encouraging, precise.

### Brand voice

Headlines are concise and grounded. CTAs are direct verbs. Microcopy acknowledges effort without hype.

- “Make today count.”
- “Small checks. Stronger streaks.”

### Wordmark and logo

The mark is a compact four-cell ascending rail: three navy squares and one teal square forming a rising cadence. The wordmark is `habitflow` in Inter with a slightly tightened `flow` span in teal.

### Signature brand color

Electric teal `#2DD4BF`, used only where the product has earned progress or asks for the next action.
