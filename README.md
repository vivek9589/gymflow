# GymFlow Backend

GymFlow is a multi-tenant SaaS backend for gym management. It handles gym owner onboarding, members, plans, subscriptions, payments, attendance, registration approvals, notifications, dashboards, and Excel reports.

This repository is the **backend only**. The frontend is deployed separately at `https://fitness-zen-desk.vercel.app`.

---

## Table of contents

- [At a glance](#at-a-glance)
- [Features](#features)
- [Tech stack](#tech-stack)
- [Prerequisites](#prerequisites)
- [Quick start](#quick-start)
- [Configuration](#configuration)
- [Database and migrations](#database-and-migrations)
- [Architecture](#architecture)
- [API reference](#api-reference)
- [Testing and verification](#testing-and-verification)
- [Docker and deployment](#docker-and-deployment)
- [Project structure](#project-structure)
- [Current security posture and known caveats](#current-security-posture-and-known-caveats)
- [Troubleshooting](#troubleshooting)
- [Contributing notes](#contributing-notes)
- [Additional docs](#additional-docs)

---

## At a glance

| Item | Value |
| --- | --- |
| Language | Java 17 |
| Framework | Spring Boot 3.2.5 |
| Build | Maven wrapper (`mvnw` / `mvnw.cmd`), no system Maven required |
| Database | MySQL 8 |
| Schema management | Flyway (`src/main/resources/db/migration`) |
| API style | REST JSON, `ApiResponse<T>` envelope |
| Auth | Stateless JWT bearer tokens |
| Docs | Swagger UI at `/swagger-ui.html`, OpenAPI JSON at `/v3/api-docs` |
| Health | `/actuator/health` |
| Default local port | `8082` (`dev` profile) |
| Production port | `8080` (container mapping configurable via `SERVER_PORT`) |
| CI/CD | GitHub Actions -> Docker Hub -> Oracle host via SSH |
| Quality gates | No lint, format, checkstyle, typecheck, or CI test step configured |
| Timezone | `Asia/Kolkata` (IST), applied to JVM, Jackson, and Hibernate |

---

## Features

### Identity and gyms
- Gym owner registration and login.
- Owner registration also creates the gym and provisions an Evolution WhatsApp instance; if instance creation fails, the gym is marked `FAILED` but owner creation still completes.
- JWT tokens carry `email`, `gymId`, `gymName`, `ownerName`, and `role`.
- Owner profile read/update and password change.
- Forgot/reset password using a single-use token valid for 15 minutes, delivered by Gmail SMTP.
- Gym details, admin gym listing, and gym geofence/location updates.

### Members, plans, payments, and subscriptions
- Public self-registration (`/api/members/join`, multipart with optional profile photo via Cloudinary).
- Paged/filtered member listing by gym, status, search text, and plan name.
- Member update, soft delete, renewal, and profile-picture upload.
- Plan CRUD, active/inactive toggling, and per-gym plan reports.
- Payment recording and subscription creation/activation.
- A gym owns its members and plans; the service layer validates that a plan belongs to the target gym and that a phone number is not duplicated within the same gym.

### Attendance
- QR/scan-based check-in/check-out by `gymId` and `memberId`.
- Public self-service toggle using a per-member check-in token plus latitude/longitude.
- Geofence enforcement: member must be within **150 meters** of the gym coordinates.
- Expired and pending memberships are rejected.
- Live attendance feed, active count, history, today's records, and date-range reports.

### Registrations
- Public registration submission (multipart) creates a pending `RegistrationRequest`.
- Owner list/detail views with pagination and filters.
- Approval converts the request into a real member, subscription, and optional payment.
- Rejection records a reason.
- Image upload inside registration submission is currently commented out in the service, so the multipart file is accepted but not persisted.

### Notifications
- Template-driven messages stored in the database and rendered per member.
- `NotificationEvent` and `MessageLog` records track PENDING/SENT/FAILED delivery.
- Daily scheduler at **2 AM IST** sends expiry reminders to active members expiring tomorrow who have WhatsApp enabled.
- Manual scheduler trigger for testing at `GET /api/test/trigger-expiry-reminder`.
- Delivery is primarily through Evolution API WhatsApp; an n8n webhook sender exists but is not the primary bean.
- Separate email flow for password reset.

### Dashboards and reports
- Gym stats endpoint for dashboard cards.
- Revenue, member, and attendance report DTOs.
- Excel downloads (Apache POI) for attendance, members, and revenue.

---

## Tech stack

- **Core:** Spring Web, Spring Data JPA, Spring Security, Bean Validation, Spring Mail, Actuator.
- **Persistence:** MySQL 8, Flyway, Hibernate.
- **Auth:** `io.jsonwebtoken:jjwt` 0.13.0.
- **Mapping/utilities:** ModelMapper, Lombok.
- **Reporting:** Apache POI OOXML.
- **Integrations:** Cloudinary, Evolution API, Redis (for Evolution), n8n webhooks, Gmail SMTP.
- **API docs:** springdoc-openapi UI 2.6.0.
- **Containers:** Dockerfile (multi-stage), Docker Compose, nginx reverse proxy.

---

## Prerequisites

- JDK 17 or newer.
- Docker and Docker Compose (recommended for the full stack).
- MySQL 8 reachable from the application.
- Accounts/credentials for integrations used by the profile you run:
  - Gmail SMTP for password reset.
  - Cloudinary for member profile photos.
  - Evolution API for WhatsApp notifications.
  - n8n webhook for the alternate notification sender.
- No system Maven install is needed; use the included wrapper.

---

## Quick start

### 1. Local JVM development (`dev`, port 8082)

Create a MySQL database named `gym_saas` and ensure the `DB_*` values in `.env.dev` match your local MySQL user. That template targets a local MySQL instance at `localhost:3306`.

Spring Boot does **not** automatically read `.env` files. Export the variables in your shell first. From PowerShell:

```powershell
Get-Content .env.dev | ForEach-Object {
    if ($_ -match '^\s*([^#=]+)=(.*)$') {
        Set-Item -Path "Env:$($Matches[1].Trim())" -Value $Matches[2].Trim()
    }
}
$env:SPRING_PROFILES_ACTIVE = 'dev'
.\mvnw.cmd spring-boot:run
```

On macOS/Linux:

```bash
set -a
. ./.env.dev
set +a
export SPRING_PROFILES_ACTIVE=dev
./mvnw spring-boot:run
```

Then open:

- Swagger UI: <http://localhost:8082/swagger-ui.html>
- Health: <http://localhost:8082/actuator/health>

Flyway creates the schema on first startup. Do not create tables manually.

### 2. Full containerized stack (production-like)

The production compose file expects a root `.env` with the variables in the [Configuration](#configuration) table. A tracked [.env.example](.env.example) template is provided; copy it and replace every placeholder. `.env` itself is gitignored.

```powershell
Copy-Item .env.example .env   # then edit .env with real values

# Build the application image locally (or let CI push it to Docker Hub)
docker build -t vivek9589/gymflow:latest .

# Start MySQL, Redis, Evolution API, the app, and nginx
docker compose --env-file .env -f docker-compose.yml -f docker-compose.prod.yml up -d
```

Verify:

```powershell
curl http://localhost/actuator/health
```

> **Important:** plain `docker compose up` automatically merges `docker-compose.override.yml`, which is an older local overlay with an inconsistent `mysql` service and a `.env.dev` database URL that points to `localhost` from inside a container. Prefer the explicit `-f` commands above.

### 3. Build only

```powershell
.\mvnw.cmd clean package -DskipTests
```

The executable JAR is written to `target/`.

---

## Configuration

### Variable reference

Values in `.env` / `.env.dev` are environment variables; Compose also uses them for interpolation. Never commit real credentials.

| Variable | Used by | Default | Notes |
| --- | --- | --- | --- |
| `SPRING_PROFILES_ACTIVE` | Spring Boot, Compose | `dev` | `dev` -> port 8082; `prod` -> port 8080. Dockerfile forces prod via system property. |
| `SERVER_PORT` | Spring Boot, Compose | 8082 dev / 8080 prod | Container host mapping in prod compose. |
| `DB_URL` | Spring datasource | none | JDBC URL. Use `shared-mysql:3306` inside Compose, `localhost:3306` on the host. |
| `DB_USER` | Spring/Compose | none | MySQL application user. |
| `DB_PASSWORD` | Spring/Compose | none | MySQL application password. |
| `DB_ROOT_PASS` | Compose | none | MySQL root password. |
| `DB_NAME` | Compose | none | Application database name. |
| `JWT_SECRET` | JWT signing | none | HMAC key; must be long enough for `Keys.hmacShaKeyFor` (>= 256 bits recommended). |
| `JWT_EXPIRATION` | JWT | 3600000 ms in `JwtUtil` | Token lifetime in milliseconds. |
| `EVO_INTERNAL_URL` | Evolution API | none | Internal service URL such as `http://evolution_api:8080`. |
| `EVO_API_KEY` | Evolution API | none | API key header. |
| `N8N_WEBHOOK_URL` | n8n sender | none | Webhook endpoint. |
| `MAIL_USER` | Spring Mail | none | Gmail sender account. |
| `MAIL_PASS` | Spring Mail | none | Gmail app password. |
| `TWILIO_WHATSAPP_API_URL` | Prod Twilio config | none | Required in prod profile. |
| `TWILIO_ACCOUNT_SID` | Prod Twilio config | none | Required in prod profile. |
| `TWILIO_AUTH_TOKEN` | Prod Twilio config | none | Required in prod profile. |
| `CLOUDINARY_CLOUD_NAME` | Cloudinary | dev has a checked-in default | No default in prod. |
| `CLOUDINARY_API_KEY` | Cloudinary | dev has a checked-in default | No default in prod. |
| `CLOUDINARY_API_SECRET` | Cloudinary | dev has a checked-in default | No default in prod. |
| `IMAGE_TAG` | Compose/CI | `latest` in `.env` | CI currently pushes `latest` unconditionally. |

`EVO_DB_NAME` and `APP_FRONTEND_URL` appear in `.env` but are not consumed by the checked-in Spring properties or Compose files; the Evolution DB name is set explicitly in each Compose file (`evolution` in base, `evolution_db` in prod), and frontend URLs are hardcoded in properties, CORS, and Swagger config. `.env.example` uses Compose-oriented values (`prod`, port 8080, `shared-mysql`); use `.env.dev` for host-side development.

### Profile behavior

| Profile | Port | Flyway | Notes |
| --- | --- | --- | --- |
| `dev` | 8082 | enabled, `classpath:db/migration`, `baseline-on-migrate=true` | Debug logging for security/web/springdoc; Cloudinary defaults present. |
| `prod` | 8080 | enabled, same migration location | INFO logging, restricted actuator exposure to `health`, all secrets required. |
| Docker image | 8080 entrypoint | prod | `ENTRYPOINT` sets `-Dspring.profiles.active=prod`, which overrides env-based profile selection. |

### Actuator exposure

The base `application.properties` exposes `health`, `metrics`, `info`, and `prometheus` with details always shown. The prod profile narrows exposure to `health` only and enables probes/DB health. `SecurityConfig` permits `/actuator/**` without authentication.

### CORS

Allowed origins are declared in two places and are not identical:

- `SecurityConfig`: `http://localhost:5173`, `http://localhost:3000`, `https://fitness-zen-desk.vercel.app`, `https://gymflow.duckdns.org`.
- `WebConfig`: `http://localhost:5173`, `http://localhost:3000`, `https://fitness-zen-desk.vercel.app`, `http://localhost:8080`.

Update both when adding a frontend origin.

---

## Database and migrations

- Schema is owned by Flyway migrations in `src/main/resources/db/migration`.
- `spring.jpa.hibernate.ddl-auto=none`: Hibernate never creates or updates tables.
- `spring.flyway.baseline-on-migrate=true` allows migration of an existing non-empty schema without history.
- Current migrations are `V1` through `V14` and cover:
  - `V1` bootstrap schema plus seed data for the core gym domain (owners, gyms, members, plans, attendance, notification channels/templates, and legacy sample rows),
  - notification events and message logs,
  - subscriptions and payments,
  - gym WhatsApp fields and geofence/check-in token fields,
  - password reset tokens,
  - registration requests and their refactoring,
  - seeded/updated notification templates (`V1`, `V8`, `V9`, `V10`).
- Root `init.sql` is mounted only by `docker-compose.prod.yml` to create `gym_saas` and `evolution_db` and grant privileges on first MySQL initialization.
- `evolution.sql/` is an empty directory; it is not the migration source.
- Never edit an already-applied migration. Add a new `V<n>__description.sql` file instead; changing applied SQL causes Flyway checksum validation failures.

---

## Architecture

```text
Client
  -> SecurityConfig URL rules + JwtAuthenticationFilter
  -> Controller (DTO validation)
  -> Service (transactional business rules)
  -> Repository / JPA entities
  -> MySQL 8

Service layer also calls:
  CloudinaryService        -> Cloudinary (profile images)
  EvolutionWhatsAppSender  -> Evolution API -> Redis/MySQL (messages)
  N8nWebhookSender         -> n8n webhook
  EmailService             -> Gmail SMTP
  ReportsServiceImpl       -> Apache POI (XLSX generation)
```

### Key architectural facts

- Code is organized by feature under `com.gymflow.gymflow`: `auth`, `gym`, `member`, `plan`, `payment`, `attendance`, `registration`, `notification`, `dashboard`, `report`.
- Each feature usually owns `controller`, `dto`, `entity`, `repository`, `service`, and `service.impl` subpackages.
- `common` contains the `ApiResponse<T>` envelope, custom exceptions, `GlobalExceptionHandler`, and `CloudinaryService`.
- `config` contains security, Swagger, web/CORS/static-resource config, and shared beans.
- The application entrypoint is `GymflowApplication`, which enables scheduling and async execution.
- Multi-tenancy is gym-centric: most reads/writes take a `gymId`, and services validate ownership of plans and members. There is no row-level security layer.
- All dates use `Asia/Kolkata`: JVM default, Jackson serialization, and Hibernate JDBC timezone.

---

## API reference

All times are IST. Most endpoints return:

```json
{
  "success": true,
  "message": "Optional message",
  "data": {},
  "timestamp": "2026-01-01T00:00:00"
}
```

Notification controllers and the Excel download endpoint return raw text or bytes instead of the envelope.

### Access legend

- **Public** - permitted by `SecurityConfig` and skipped by the JWT filter.
- **Auth** - requires `Authorization: Bearer <token>`.
- **Owner-intent** - carries `@PreAuthorize("hasRole('OWNER')")`; see [security posture](#current-security-posture-and-known-caveats) because method security is not enabled.
- **Admin-intent** - carries `@PreAuthorize("hasRole('ADMIN')")`, also not enforced by method security.

<details>
<summary><strong>Full endpoint inventory</strong></summary>

#### Auth (`/api/auth`)

| Method | Path | Access | Purpose |
| --- | --- | --- | --- |
| POST | `/login` | Public | Login; returns JWT in `data.token`. |
| POST | `/register` | Public | Register owner, gym, and WhatsApp instance. |
| POST | `/logout` | Auth | Logout hook; currently a no-op. |
| POST | `/forgot-password` | Auth (current config) | Send 15-minute reset token by email. |
| POST | `/reset-password` | Auth (current config) | Reset password with token. |
| GET | `/profile` | Auth | Get authenticated owner profile. |
| PUT | `/profile` | Auth | Update owner/gym profile fields. |
| PUT | `/change-password` | Auth | Change password after verifying old password. |

#### Gyms (`/api/gyms`)

| Method | Path | Access | Purpose |
| --- | --- | --- | --- |
| PUT | `/{id}` | Auth / Owner-intent | Update gym details. |
| PUT | `/{gymId}/location` | Auth | Update geofence coordinates. |
| GET | `/{id}` | Auth / Owner-intent | Gym details. |
| GET | `/` | Auth / Admin-intent | List all gyms. |

A `/api/gyms/public/**` route is permitted by security config, but its controller handler is commented out.

#### Members (`/api/members`)

| Method | Path | Access | Purpose |
| --- | --- | --- | --- |
| POST | `/join` | Public | Multipart self-registration with optional photo. |
| POST | `/renew` | Auth / Owner-intent | Renew membership with payment details. |
| GET | `/gym/{gymId}` | Auth | Paged member list with filters. |
| DELETE | `/{memberId}` | Auth / Owner-intent | Soft-delete/deactivate member. |
| PUT | `/{id}` | Auth / Owner-intent | Update member. |
| GET | `/{id}` | Auth / Owner-intent | Member details. |
| PATCH | `/{id}/profile-picture` | Auth | Multipart Cloudinary profile-photo upload. |

#### Plans (`/api/plans`)

| Method | Path | Access | Purpose |
| --- | --- | --- | --- |
| POST | `/gym/{gymId}` | Auth / Owner-intent | Create plan. |
| GET | `/gym/{gymId}` | Auth | List active plans. |
| GET | `/gym/{gymId}/all` | Auth | List all plans. |
| PATCH | `/{id}/status` | Auth | Toggle active status. |
| GET | `/{planId}` | Auth | Plan details. |
| PUT | `/{planId}` | Auth / Owner-intent | Update plan. |
| DELETE | `/{planId}` | Auth / Owner-intent | Delete/inactivate plan. |
| GET | `/report/{gymId}` | Auth / Owner-intent | Plan report. |

#### Payments and subscriptions

| Method | Path | Access | Purpose |
| --- | --- | --- | --- |
| POST | `/api/payments` | Auth | Record a payment. |
| POST | `/api/subscriptions` | Auth | Create a subscription. |

#### Attendance (`/api/attendance`)

| Method | Path | Access | Purpose |
| --- | --- | --- | --- |
| POST | `/scan/{gymId}/{memberId}` | Public | QR/scan attendance toggle. |
| POST | `/toggle` | Public | Token + GPS self check-in/out with 150 m geofence. |
| GET | `/search-member` | Auth | Search members for manual attendance. |
| GET | `/live/{gymId}` | Auth | Live attendance feed. |
| GET | `/stats/{gymId}` | Auth | Active check-in count. |
| GET | `/member/{memberId}` | Auth | Member attendance history. |
| GET | `/today/{gymId}` | Auth | Today's attendance. |
| GET | `/report/{gymId}` | Auth | Attendance for a date range. |

#### Registrations (`/api/registrations`)

| Method | Path | Access | Purpose |
| --- | --- | --- | --- |
| POST | `/` | Public | Multipart registration submission. |
| GET | `/gym/{gymId}` | Public (URL) / Owner-intent | Paged registration list. |
| GET | `/{id}` | Public (URL) / Owner-intent | Registration details. |
| PATCH | `/{id}/approve` | Public (URL) / Owner-intent | Approve and convert to member. |
| PATCH | `/{id}/reject` | Public (URL) / Owner-intent | Reject with reason. |

#### Notifications

| Method | Path | Access | Purpose |
| --- | --- | --- | --- |
| POST | `/api/notifications/send` | Auth | Send template to one member. |
| POST | `/api/notifications/promotion/all` | Auth | Send template to all members. |
| GET | `/api/notifications/{id}/status` | Auth | Notification event status. |
| GET | `/api/notifications/logs` | Auth | All notification events. |
| GET | `/api/test/trigger-expiry-reminder` | Auth | Manually run expiry reminder job. |

#### Dashboard and reports

| Method | Path | Access | Purpose |
| --- | --- | --- | --- |
| GET | `/api/dashboard/stats/{gymId}` | Public | Dashboard stats. |
| GET | `/api/reports/revenue/{gymId}?year=` | Auth / Owner-intent | Revenue report. |
| GET | `/api/reports/members/{gymId}` | Auth / Owner-intent | Member report. |
| GET | `/api/reports/attendance/{gymId}` | Auth / Owner-intent | Attendance report. |
| GET | `/api/reports/download/{type}/{gymId}?year=` | Auth / Owner-intent | XLSX download; `type` = `attendance`, `members`, or `revenue`; `year` defaults to 2026. |

#### Operations

| Method | Path | Access | Purpose |
| --- | --- | --- | --- |
| GET | `/actuator/health` | Public | Container health check. |
| GET | `/v3/api-docs` | Public | OpenAPI JSON. |
| GET | `/swagger-ui.html` | Public | Interactive API docs. |

</details>

`SecurityConfig` permits `/api/auth/refresh`, but no refresh handler exists in `AuthController`.

---

## Testing and verification

There is one test class: `GymflowApplicationTests.contextLoads`. It boots the full Spring context, so it needs the same env vars and database as a running app.

```powershell
# Full verification
.\mvnw.cmd test

# Focused context-load test
.\mvnw.cmd test -Dtest=GymflowApplicationTests#contextLoads

# Compile/package without the DB-dependent test
.\mvnw.cmd clean package -DskipTests
```

There are no lint, format, checkstyle, or typecheck plugins in `pom.xml`, and GitHub Actions does **not** run tests; it only builds and pushes the Docker image before deploying.

---

## Docker and deployment

### Files

| File | Role |
| --- | --- |
| `Dockerfile` | Multi-stage Maven build + JRE 17 runtime; forces prod profile. |
| `docker-compose.yml` | Base stack: MySQL, Redis, Evolution API, app image. |
| `docker-compose.override.yml` | Legacy local overlay; auto-merged by plain `docker compose up`. |
| `docker-compose.prod.yml` | Full production stack including nginx and health checks. |
| `docker-compose.staging.yml` | Staging stack; expects `.env.staging`, which is not present in this repo. |
| `nginx.conf` | Proxies `/` to `gymflow-app:8080` and `/evolution/` to `evolution_api:8080`. |
| `init.sql` | Creates databases/grants on first MySQL init. |

### CI/CD flow

`.github/workflows/deploy.yml` triggers on push to `master`:

1. Checkout source.
2. Set up Docker Buildx.
3. Log in to Docker Hub using `DOCKER_USERNAME` / `DOCKER_PASSWORD` secrets.
4. Build and push a multi-arch (`linux/amd64`, `linux/arm64`) image tagged `.../gymflow:latest`.
5. SSH into the Oracle host using `SSH_HOST`, `SSH_USER`, `SSH_PRIVATE_KEY`.
6. In `/home/ubuntu/gymflow`, run `docker-compose pull` and `docker-compose up -d --remove-orphans`.

The workflow does not pass `-f`, so any local `docker-compose.override.yml` on the server is auto-merged and can change the deployed stack. No tests run in the pipeline. The workflow hardcodes `latest`, while Compose reads `${IMAGE_TAG}`.

### Manual production deploy

```bash
cd /home/ubuntu/gymflow
docker-compose pull
docker-compose up -d --remove-orphans
```

---

## Project structure

```text
.
├── .env.example                      # Safe template; copy to .env and fill values
├── .github/workflows/deploy.yml       # CI/CD deploy on push to master
├── .mvn/wrapper/                     # Maven wrapper config
├── docker-compose*.yml               # Local, prod, and stack variants
├── Dockerfile                        # Multi-stage app image
├── init.sql                          # MySQL bootstrap (prod compose)
├── nginx.conf                        # Reverse proxy
├── src/main/java/com/gymflow/gymflow/
│   ├── GymflowApplication.java       # Entry point (scheduling + async)
│   ├── auth/                         # Owner auth, JWT, password reset
│   ├── attendance/                   # Check-in/out, geofence, reports
│   ├── common/                       # ApiResponse, exceptions, Cloudinary
│   ├── config/                       # Security, Swagger, CORS, beans
│   ├── dashboard/                    # Dashboard stats
│   ├── gym/                          # Gym details and location
│   ├── member/                       # Members, profiles, renewals
│   ├── notification/                 # Templates, senders, scheduler
│   ├── payment/                      # Payments and subscriptions
│   ├── plan/                         # Plans
│   ├── registration/                 # Registration request workflow
│   └── report/                       # DTO reports and XLSX generation
├── src/main/resources/
│   ├── application.properties        # Shared config, actuator, Swagger, timezone
│   ├── application-dev.properties    # Dev datasource, logging, integrations
│   ├── application-prod.properties   # Prod datasource, mail, integrations
│   ├── db/migration/                 # Flyway SQL (V1-V14)
│   └── templates/                    # Email templates
└── src/test/java/...                 # Single context-load test
```

---

## Current security posture and known caveats

These are observable in the current code and matter when changing auth or exposing endpoints:

- `@PreAuthorize` annotations are present on many controller methods, but no `@EnableMethodSecurity` is configured, so they are not enforced. The real boundary is `SecurityConfig` URL matching plus `JwtAuthenticationFilter`.
- The public allowlist is duplicated in `SecurityConfig` and `JwtAuthenticationFilter.shouldNotFilter`; update both together.
- `/api/registrations/**` and `/api/dashboard/**` are public by URL config, including owner-intent registration approval/rejection endpoints.
- `/api/auth/forgot-password` and `/api/auth/reset-password` are not publicly permitted, so unauthenticated users cannot currently use password recovery without a bearer token.
- `/api/auth/refresh` is permitted and bypassed by the JWT filter but has no controller handler.
- `/api/gyms/public/**` is permitted but has no active handler.
- Logout is a TODO: no blacklist or token invalidation is implemented.
- `docker-compose.override.yml` is stale relative to the production stack; prefer explicit compose files.
- Revenue report endpoints accept a `year` parameter, but `ReportsServiceImpl` currently queries using `LocalDate.now().getYear()`.
- `.env` is gitignored, but `.env.dev` is tracked and contains non-production credentials; replace them before using either file outside local development.
- Base `docker-compose.yml` points Evolution at database `evolution`, while `init.sql` creates `evolution_db`; `docker-compose.prod.yml` uses `evolution_db`.
- `nginx.conf` exposes port 443 but contains no TLS certificate configuration.
- Swagger config hardcodes server URLs, including a specific IP; update it for new environments.
- Twilio account SID/token are bound in prod properties, but `WhatsappSender` does not use them for authentication; that sender is legacy and not primary.
- `docker-compose.staging.yml` references a missing `.env.staging` and a different DB scheme, so staging is not turnkey.

---

## Troubleshooting

| Symptom | Likely cause | Fix |
| --- | --- | --- |
| `Could not resolve placeholder 'DB_URL'` | Environment variables not exported for host-side run. | Export variables from `.env.dev`/`.env` before `mvnw`, or run via Compose. |
| App starts but Flyway fails validation | An applied migration was edited. | Restore the original checksum or add a new versioned migration. |
| `401` on an endpoint you expected to be public | Public path missing from either security allowlist. | Update both `SecurityConfig` and `JwtAuthenticationFilter.shouldNotFilter`. |
| `403`/role checks appear ignored | Method security is not enabled. | Enforce via `SecurityConfig` or add `@EnableMethodSecurity` deliberately. |
| WhatsApp send fails with "instance not configured" | Gym has no `whatsapp_instance`, usually because Evolution instance creation failed during owner registration. | Check Evolution API availability and gym WhatsApp status; recreate instance. |
| CORS preflight fails in browser | Origin missing from one of the two CORS declarations. | Update both `SecurityConfig` and `WebConfig`. |
| Container app uses `localhost` database | Running the legacy override compose. | Use `docker compose --env-file .env -f docker-compose.yml -f docker-compose.prod.yml`. |
| Test fails with DB connection error | Context-load test needs a reachable MySQL. | Start MySQL and export datasource vars before `mvnw test`. |

---

## Contributing notes

- Run `.\mvnw.cmd clean package -DskipTests` for a quick compile, and `.\mvnw.cmd test` with a database available before submitting changes.
- Add Flyway migrations for schema changes; never edit applied migrations.
- Keep secrets out of Git; `.env` is ignored by design.
- If adding a public endpoint, update both security allowlists and the API docs.
- Use `ApiResponse<T>` for new JSON endpoints unless returning a file or raw text.
- Keep date handling in `Asia/Kolkata`.
- See [AGENTS.md](AGENTS.md) for compact agent/session guidance.

---

## Additional docs

- [AGENTS.md](AGENTS.md) - repo-specific instructions for AI coding sessions.
- [.env.example](.env.example) - environment variable template with placeholders only.
- [HELP.md](HELP.md) - generated Spring Initializr reference links.
- Swagger UI - `/swagger-ui.html` when the app is running.

## License

No license file is present in this repository.
