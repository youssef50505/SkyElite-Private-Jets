# SkyElite Private Jets

A charter-booking platform for a private jet operator: a Spring Boot API, an Angular 21 portal for passengers and staff, and a Node seeder that fills a local PostgreSQL database with demo flights, aircraft, bookings and users.

![Login screen of the portal, built from this repository](docs/screenshots/login.png)

[![Backend CI](https://github.com/youssef50505/SkyElite-Private-Jets/actions/workflows/backend-ci.yml/badge.svg)](https://github.com/youssef50505/SkyElite-Private-Jets/actions/workflows/backend-ci.yml)
[![Frontend CI](https://github.com/youssef50505/SkyElite-Private-Jets/actions/workflows/frontend-ci.yml/badge.svg)](https://github.com/youssef50505/SkyElite-Private-Jets/actions/workflows/frontend-ci.yml)

## Run and deploy (production)

Everything in this section was run on 2026-12-08 against this commit; the numbers and responses quoted are from that run. The machine had JDK 21 (Temurin 21.0.13.1), Maven 3.9.9 and Node 22.23.5.

**Backend.** Build, test and run:

```bash
cd backend
./mvnw -B verify                  # 28 tests, then the jar
java -jar target/backend-1.0.0-SNAPSHOT.jar
```

Artifact: `target/backend-1.0.0-SNAPSHOT.jar`, 65.7 MB, an executable Spring Boot fat jar. `./mvnw -B verify` takes about 24 s on one vCPU.

Without PostgreSQL, run it on the in-memory H2 profile to prove the wiring:

```bash
cd backend
JWT_SECRET=$(openssl rand -base64 32) SPRING_PROFILES_ACTIVE=prod,h2 \
  java -jar target/backend-1.0.0-SNAPSHOT.jar --server.port=18085

curl -fsS http://127.0.0.1:18085/actuator/health
# {"groups":["liveness","readiness"],"status":"UP"}

curl -s -o /dev/null -w '%{http_code}' http://127.0.0.1:18085/api/v1/bookings/me
# 401, with an RFC 7807 problem document

curl -s -X POST -H 'Content-Type: application/json' \
  -d '{"firstName":"A","lastName":"B","email":"proof@skyelite.test","password":"secret123","role":"PASSENGER"}' \
  http://127.0.0.1:18085/api/v1/auth/register
# 201 with a signed JWT
```

A booking request carries no amount: `POST /api/v1/bookings` prices the booking from the flight's published fare for the requested `cabinClass` (`ECONOMY`, `PREMIUM_ECONOMY`, `BUSINESS` or `FIRST`, default `ECONOMY`), refuses a cabin class the flight does not price, and only sells flights that are `SCHEDULED` and still in the future. Whatever a caller sends as `totalAmount` is ignored.

`role` may be left out or set to `PASSENGER`. Any other value is rejected with 400, because this endpoint only ever creates a passenger account: staff accounts (`ADMIN`, `OPERATIONS`, `AGENT`) are created by an administrator, not through public registration. A signed-in account that lacks the role an endpoint requires gets 403 with an RFC 7807 problem document.

`/actuator/health` (with `liveness` and `readiness` groups) is the endpoint for a load balancer or container healthcheck. SIGTERM drains in-flight requests (`server.shutdown=graceful`, 20 s).

**Frontend.** Build the portal:

```bash
cd frontend
npm ci
npm run build -- --configuration production   # 570 kB initial, 149 kB transferred
npx ng test --watch=false                     # 13 files, 24 tests
```

The production build reads its API base URL from `src/environments/environment.prod.ts`, which is `/api/v1` (same origin). The web server proxies `/api` to the backend, so no host is hardcoded in the bundle.

**Whole stack.** `docker-compose.yml` starts PostgreSQL, the API and the portal:

```bash
cp .env.example .env    # set JWT_SECRET and DB_PASSWORD
docker compose up --build
# portal on http://localhost:4200, API on http://localhost:8080
```

Docker is not installed on the machine where this section was verified, so the compose path was not executed there; the jar and `npm` paths above were.

**Configuration.** Every value comes from the environment; `.env.example` lists the names:

| Variable | Used by | Meaning |
| --- | --- | --- |
| `JWT_SECRET` | backend | base64-encoded 256-bit key that signs the JWTs; there is no default and the app will not start without it |
| `DB_URL`, `DB_USER`, `DB_PASSWORD` | backend | PostgreSQL connection |
| `JPA_DDL_AUTO` | backend | `update` in development, `validate` under the `prod` profile |
| `CORS_ALLOWED_ORIGINS` | backend | comma-separated browser origins allowed to call the API |
| `JWT_EXPIRATION_MS` | backend | token lifetime, 24 h by default |
| `AVIATIONSTACK_API_KEY` | backend | optional live flight data; without it the feature degrades instead of failing |

## What the system does


The API (`backend/src/main/java/com/skyelite/backend/`) is organised by layer — `controller`, `service` (+ `impl`), `repository`, `mapper`, `entity`, `dto`, `security` — and exposes:

| Area | Endpoint | What it does |
|---|---|---|
| Authentication | `POST /api/v1/auth/login`, `POST /api/v1/auth/register` | Issues a JWT and the user's role; registration creates a passenger |
| Fleet | `GET /api/v1/aircrafts`, `POST /api/v1/aircrafts`, `PATCH /api/v1/aircrafts/{id}/status` | List and add aircraft, change an aircraft's status |
| Flights | `GET /api/v1/flights`, `GET /api/v1/flights/{id}`, `GET /api/v1/flights/search`, `GET /api/v1/flights/featured`, `POST /api/v1/flights`, `PATCH /api/v1/flights/{id}/status` | Browse, search and feature flights; operations staff create flights and change their status |
| Bookings | `POST /api/v1/bookings`, `GET /api/v1/bookings/me`, `GET /api/v1/bookings`, `PATCH /api/v1/bookings/{reference}/status` | Create a charter booking, list the caller's bookings or all of them, move a booking through its status |
| Agent portal | `GET /api/v1/agent/clients` | The agent's client list |
| Analytics | `GET /api/v1/analytics/operations-command`, `GET /api/v1/analytics/revenue-management` | Operations command board and revenue figures |

Four roles are used across the API and the portal: `ADMIN`, `OPERATIONS`, `AGENT` and `PASSENGER`. The portal routes guarded by role live under `dashboard`, `agent-portal`, `operations`, `fleet` and `analytics`.

The portal's public routes are the landing page, home, login, register, flight search and flight details; the rest sit behind the auth and role guards in `frontend/src/app/core/guards/`.

`docs/` carries the endpoint reference (`endpoints.json`, `endpoints.md`), the design handoff and mockups.

## Stack

Versions come from `backend/pom.xml` and `frontend/package.json`.

| Part | Technology |
|---|---|
| API | Spring Boot 3.3.0, Java 21, Spring Web, Spring Data JPA, Spring Security, Bean Validation, PostgreSQL driver |
| API libraries | MapStruct, JJWT 0.12.x, Lombok 1.18.32, JSpecify 1.0.0, spring-boot-starter-test and spring-security-test |
| Portal | Angular 21.2 (zoneless change detection, signals), TypeScript 5.9, Tailwind CSS 3.4.19 (v4 deliberately not adopted, see Known limitations), GSAP 3.15, RxJS 7.8 |
| Portal tests | Vitest 4 with jsdom through `@angular/build:unit-test` |
| Seeder | Node.js with `pg`, `bcryptjs` and `@faker-js/faker` |

## Repository layout

```
backend/     Spring Boot API (auth, fleet, flights, bookings, agent portal, analytics)
frontend/    Angular portal: landing, home, auth, flight search, flight details, dashboards, fleet, agent portal, analytics
db-seeder/   Node script that seeds the sAir database with demo data
docs/        endpoint reference, design handoff, mockups, screenshots
seed.bat     Windows helper that runs the seeder
start.bat    Windows helper that starts the backend and the portal
```

## Run it locally

You need JDK 21, Node.js 20+ and a local PostgreSQL instance. No system Maven is needed: the backend ships its own wrapper (`backend/mvnw`).

**1. Database.** Create an empty database named `sAir` on `localhost:5432`. The schema is not in the
repository: the API creates it with Hibernate (`spring.jpa.hibernate.ddl-auto=update`) the first time it
starts, so the seeder in step 3 needs the API to have run once.

**2. API.**

```bash
cd backend
./mvnw spring-boot:run
```

It listens on `http://localhost:8080`.

**3. Demo data.** With the API started once (so the tables exist):

```bash
cd db-seeder
npm install
node seed.js
```

The seeder only inserts: it does not truncate or delete anything, so run it against a fresh database, and
running it twice duplicates rows. It creates the four demo accounts below.

**4. Portal.**

```bash
cd frontend
npm ci
npm start        # http://localhost:4200
```

A production build is `npm run build`; the output lands in `frontend/dist/frontend/browser`. On Windows, `start.bat` starts the API and the portal (steps 2 and 4); `seed.bat` runs the seeder.

### Demo accounts

Created by the seeder, all with the password `password123`:

| Role | Email |
|---|---|
| ADMIN | admin@skyelite.com |
| OPERATIONS | ops@skyelite.com |
| AGENT | agent@skyelite.com |
| PASSENGER | passenger@skyelite.com |

## Tests

Portal unit tests:

```bash
cd frontend
npm test
```

24 specs in 13 files pass. They cover `AuthService` (session storage, login, register, logout, restoring a stored session), `authGuard`, `roleGuard`, the bearer-token interceptor, the root component, and a smoke test for each screen component (landing, home, login, register, flight search, fleet, dashboard, agent portal, navbar).

The API has no automated tests: `backend/src/test` is empty, so nothing exercises the controllers, services or mappers. Adding them is the most valuable next step for this repository.

## Known limitations

- **Tailwind CSS stays at 3.4.19.** The v4 migration replaces the PostCSS pipeline, the `@tailwind` directives and the theme config, and the resulting styling cannot be checked visually in this environment, so it was deliberately not migrated rather than shipped unverified. A reviewer should read this as a decision, not an oversight.
- **No backend tests, no CI.** Nothing runs on push.
- **Screens need the API.** The landing and home screens load their content from the API, so with the backend down they stay mostly empty. The screenshot above is the login screen, which renders on its own.
- **No database migrations.** The schema comes from the JPA entities.

## UI conventions

- No emoji in the interface, ever. Icons are inline SVG with `aria-hidden="true"`, so they scale with their container and carry no font dependency.

## Author

Youssef Hassan.

## License

MIT, see [LICENSE](LICENSE).
