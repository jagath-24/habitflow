# Daily Habit Tracker Requirements

## Product goal

Build a secure, mobile-first daily habit tracker for a single user account. Users can maintain a daily routine, preserve historical records when habits are archived, and understand consistency through streaks and monthly/yearly analytics. All calendar behavior uses the `Asia/Kolkata` timezone.

## Functional requirements

### Authentication

- A user can register with a display name, email address, and password.
- A user can log in with email and password.
- Passwords are stored as BCrypt hashes and are never returned by the API.
- Authenticated API requests use a signed JWT bearer token.
- Habit data is isolated by authenticated user; users cannot access another user's habits, logs, or statistics.

### Habits

- A user can create a daily habit with a name, optional description, and color.
- A user can edit an existing habit.
- A user can archive a habit. Archived habits disappear from the active routine but their past logs remain available to historical statistics.
- A habit has a creation date and optional archive date. A habit counts toward completion for dates after creation and before its archive date.
- Active habit lists are ordered by creation order and expose today’s completion state.

### Habit logs

- A user can mark an eligible habit done or undone for today or any past date.
- Future dates are rejected by the API and are not offered as writable dates in the UI.
- A log is unique per habit and calendar date; marking the same date again updates the existing record.
- A habit cannot be logged before its creation date or on/after its archive date.
- Empty routines are handled explicitly: completion is 0% when there are no applicable habits.

### Statistics

- The month endpoint returns one database-aggregated daily completion record for each date in the requested month, plus summary totals.
- The year endpoint returns database-aggregated monthly completion percentages and daily heatmap values for the requested year.
- Completion percentage is `completed applicable habits / applicable habits * 100`, rounded to the nearest whole number. Missing logs count as incomplete.
- Future dates are returned as future and excluded from current progress totals.
- Current streak is the number of consecutive completed days ending today; if today is not complete, it is 0.
- Longest streak is the largest consecutive run of completed days in the user’s history.
- A completed day is a day on which every habit applicable to that date has a completed log and at least one habit is applicable.

## Frontend requirements

- React with Vite and Recharts.
- Mobile-first layout that remains usable on desktop widths.
- Dark mode is the default visual mode, with a toggle persisted in local storage.
- Midnight Momentum visual direction: deep navy surfaces, electric teal progress accents, compact data-dense cards, Inter typography.
- The authenticated shell includes a dashboard, habit management controls, a date navigator, completion indicators, streak summary, monthly bar chart, yearly monthly chart, and calendar heatmap.
- Include clear loading, empty, validation, authentication, and API error states.
- Dates shown to users use the Asia/Kolkata calendar day.

## Backend requirements

- Spring Boot 3.x on Java 21.
- Controller, service, repository, DTO, validation, and global exception handling layers.
- MySQL 8 with Flyway migrations.
- Required tables: `users`, `habits`, `habit_logs`; unique constraint on `(habit_id, log_date)`.
- JWT security with BCrypt password hashing.
- Month and year stats exposed as separate endpoints with aggregation performed in SQL.
- Automated tests cover streak calculation and completion percentage logic.

## Delivery requirements

- Docker Compose runs MySQL and the application stack with environment variables.
- `.env.example` documents all required configuration.
- README explains local setup, test commands, API behavior, and Docker usage.
- No placeholder code, fake API responses, or unfinished sections.
