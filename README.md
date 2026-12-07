# LMS Backend

The backend of the Library Management System coursework: Kotlin, Spring Boot 4, PostgreSQL 18.

Built so far: the core (security, database plumbing, error and paging conventions, migrations, tests) and **account access** — signup with an emailed verification code, login and token refresh under `/api/v1/auth`. Further features are added per capability module (see `AGENTS.md`).

## Requirements

- JDK: none to install — Gradle provisions Java 21 itself.
- PostgreSQL 18, either a local install or `docker compose up -d` (see below).
- Docker Desktop, running, for the tests.

## First-time setup on a local PostgreSQL

1. Create the application role once per PostgreSQL server (as `postgres`):

   ```sql
   CREATE ROLE lms_app LOGIN PASSWORD 'choose-a-password';
   ```

2. Export the credentials in `~/.zshenv` (not `~/.zshrc` — non-interactive shells ignore it):

   ```sh
   export DB_PASSWORD='choose-a-password'   # lms_app
   export FLYWAY_PASSWORD='...'             # postgres, the schema owner
   ```

3. Start Mailpit, the fake mail server that catches signup emails, then run the backend:

   ```sh
   docker compose up -d mailpit
   ./gradlew :app:bootRun --args='--spring.profiles.active=local'
   ```

   Verification codes appear in Mailpit's inbox at http://localhost:8025 instead of being delivered.

   On an empty database Flyway builds everything, schema and demo data, from `V1__baseline.sql`. A database restored from a teammate's dump already holds it, and Flyway only applies newer migrations.

## Using Docker instead

```sh
docker compose up -d
DB_PASSWORD=lms_app FLYWAY_PASSWORD=postgres ./gradlew :app:bootRun --args='--spring.profiles.active=local'
```

The container creates `lms_app` (password `lms_app`) on its first start; Flyway does the rest. Mailpit starts alongside it.

## Sending real emails (e.g. for a demo)

Outside the `local` profile the backend sends through any SMTP server. With a Gmail account:

1. Turn on 2-Step Verification for the account, then create an **app password** at https://myaccount.google.com/apppasswords.
2. Run with:

   ```sh
   export MAIL_HOST=smtp.gmail.com
   export MAIL_PORT=587
   export MAIL_USERNAME='your.account@gmail.com'
   export MAIL_PASSWORD='the 16-character app password'
   export MAIL_FROM='your.account@gmail.com'
   ```

Gmail sends up to about 500 emails a day from one account.

## Configuration

| Variable | Default | Meaning |
| --- | --- | --- |
| `DB_URL` | `jdbc:postgresql://localhost:5432/LMS` | Database URL |
| `DB_USER` / `DB_PASSWORD` | `lms_app` / — | The role the application connects as |
| `FLYWAY_USER` / `FLYWAY_PASSWORD` | `postgres` / — | The schema owner Flyway migrates as |
| `JWT_SECRET` | dev value in the `local` profile only | HS256 signing key, at least 32 bytes |
| `MAIL_HOST` / `MAIL_PORT` | Mailpit (`localhost:1025`) in the `local` profile only | SMTP server for verification emails |
| `MAIL_USERNAME` / `MAIL_PASSWORD` | — | SMTP login |
| `MAIL_FROM` | `no-reply@lms.local` in the `local` profile only | Sender address of every email |

## Useful endpoints

- `GET /actuator/health`
- `/swagger-ui.html` — API docs; authorize with a bearer token
- `POST /api/v1/auth/registrations`, `/registrations/resend`, `/registrations/verify` — signup
- `POST /api/v1/auth/login`, `/api/v1/auth/refresh` — sessions
- `POST /api/v1/auth/password-resets`, `/password-resets/verify`, `/password-resets/complete` — forgotten password
- `POST /api/v1/auth/logout`; `GET /api/v1/me`, `PUT /api/v1/me/name`, `POST /api/v1/me/password` — the logged-in user's account
- `GET /api/v1/books`, `/api/v1/books/{id}` — book search and details
- `GET /api/v1/categories`, `/api/v1/languages`, `/api/v1/books/owners` — search filter values
- `GET /api/v1/favourites`, `PUT`/`DELETE /api/v1/favourites/{book_id}` — favourites
- `GET /api/v1/books/{book_id}/reviews`, `/reviews/summary`, `PUT`/`DELETE .../reviews/mine`, `DELETE /api/v1/reviews/{id}` — reviews
- `POST /api/v1/books/{book_id}/reservations`, `GET /api/v1/reservations/mine`, `POST /api/v1/reservations/{id}/cancel` — reserving
- `GET /api/v1/reservations`, `POST /api/v1/reservations/{id}/hand-over`, `/return` — circulation desk (admins)
- `POST`/`DELETE /api/v1/books/{book_id}/waitlist`, `GET /api/v1/waitlist/mine` — waitlist and offers
- `POST /api/v1/books`, `PUT`/`DELETE /api/v1/books/{id}`, `GET /api/v1/books/mine`, `PUT`/`DELETE /api/v1/books/{id}/cover` and `/pdf` — adding and editing books
- `GET /api/v1/authors?q=`, `/api/v1/publishers?q=` — autocomplete; `GET /api/v1/files/{id}` — covers and PDFs (no token)
- `GET /api/v1/notifications`, `/notifications/unread-count`, `POST /notifications/{id}/read`, `/notifications/read-all` — the notification inbox
- `GET /api/v1/users`, `PUT /api/v1/users/{id}/role`, `DELETE /api/v1/users/{id}`; `GET`/`POST /api/v1/teacher-emails`, `DELETE /api/v1/teacher-emails/{id}`; `POST`/`PUT`/`DELETE /api/v1/categories` and `/api/v1/languages` — admin tools

## Public API docs

A read-only copy of the API docs is published by GitHub Pages from `docs/` at https://arthurdanielyan.github.io/CourseworkLMS-backend/api/. After changing an endpoint or a request/response class, regenerate it and commit the result:

```sh
./gradlew :app:exportApiDocs
```

The build fails until `docs/api/openapi.json` matches the endpoints. The error-code table on the page (`docs/api/index.html`) is written by hand.

## Tests

```sh
./gradlew build
```

Starts a PostgreSQL 18 container, builds it with the migrations, and exercises security, the database rules and the API conventions.
