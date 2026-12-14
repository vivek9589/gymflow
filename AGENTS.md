# AGENTS.md

## Build & verification
- Single-module Spring Boot 3.2.5 / Java 17 Maven project. On Windows use `.\mvnw.cmd`; there is no lint, format, checkstyle, or typecheck plugin configured.
- `.\mvnw.cmd test -Dtest=GymflowApplicationTests#contextLoads` runs the only test. It is a full `@SpringBootTest`, not a unit test: it needs a reachable MySQL and the app's env vars because Flyway runs at startup.
- Maven/Spring do **not** auto-load the root `.env`. For host-side `test`/`spring-boot:run`, export `DB_URL`, `DB_USER`, `DB_PASSWORD`, `JWT_SECRET`, `JWT_EXPIRATION`, `N8N_WEBHOOK_URL`, `EVO_INTERNAL_URL`, `EVO_API_KEY`, `MAIL_USER`, `MAIL_PASS` first. Prod also needs `CLOUDINARY_*` and `TWILIO_*`.
- `.\mvnw.cmd clean package -DskipTests` is the Dockerfile/CI build. Plain `package` runs the context-load test and therefore needs the same env/DB.

## Profiles, containers, deploy
- Active profile defaults to `dev` (port 8082) via `spring.profiles.active=${SPRING_PROFILES_ACTIVE:dev}`; prod uses 8080. The Dockerfile entrypoint hardcodes `-Dspring.profiles.active=prod`, which overrides profile env settings.
- `docker compose up` automatically merges `docker-compose.override.yml`. Do not assume that is a dev run: base `docker-compose.yml` sets `SPRING_PROFILES_ACTIVE=prod`, and `.env.dev`'s `DB_URL=jdbc:mysql://localhost:3306/...` is not reachable from inside the app container. Use explicit `-f` files for prod/staging intent.
- Pushing to `master` triggers `.github/workflows/deploy.yml`: multi-arch Docker build/push as `.../gymflow:latest`, then SSH to the Oracle host and `docker-compose pull && docker-compose up -d --remove-orphans`. CI runs no tests. The workflow hardcodes `latest` even though Compose reads `${IMAGE_TAG}`.

## Data & domain conventions
- Schema is Flyway-owned: migrations live in `src/main/resources/db/migration`; `spring.jpa.hibernate.ddl-auto=none` and `baseline-on-migrate=true`. Add a versioned SQL migration for schema changes; do not expect JPA DDL. Root `init.sql` only creates databases/grants in the prod compose; `evolution.sql/` is empty.
- JVM default timezone, Jackson, and Hibernate are all pinned to `Asia/Kolkata`; keep date handling in IST.
- JWT auth is stateless. The public-route allowlist is duplicated in `SecurityConfig` and `JwtAuthenticationFilter.shouldNotFilter`; change both when adding/removing public endpoints.
- Controllers carry `@PreAuthorize("hasRole('OWNER')")`, but no `@EnableMethodSecurity` is configured, so those annotations are not enforced. URL gating in `SecurityConfig` is the real authorization boundary.

## Layout
- Feature packages under `src/main/java/com/gymflow/gymflow` (`auth`, `gym`, `member`, `plan`, `payment`, `attendance`, `registration`, `notification`, `dashboard`, `report`) each own their controller/DTO/entity/repository/service. `common` holds `ApiResponse`, exceptions, and `CloudinaryService`; `config` wires security, Swagger, web, and shared beans. Entry point: `GymflowApplication`.
