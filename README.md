# SkyElite Private Jets

A charter-booking platform for a private jet operator: a Spring Boot API, an Angular 21 portal for passengers and staff, and a Node seeder that fills a local PostgreSQL database with demo flights, aircraft, bookings and users.

![Login screen of the portal, built from this repository](docs/screenshots/login.png)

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
| Portal | Angular 21.2 (zoneless change detection, signals), TypeScript 5.9, Tailwind CSS 3.4, GSAP 3.15, RxJS 7.8 |
| Portal tests | Vitest 4 with jsdom through `@angular/build:unit-test` |
| Seeder | Node.js with `pg`, `bcryptjs` and `@faker-js/faker` |

## Repository layout

```
backend/     Spring Boot API (auth, fleet, flights, bookings, agent portal, analytics)
frontend/    Angular portal: landing, home, auth, flight search, flight details, dashboards, fleet, agent portal, analytics
db-seeder/   Node script that resets the sAir database and generates demo data
docs/        endpoint reference, design handoff, mockups, screenshots
seed.bat     Windows helper that runs the seeder
start.bat    Windows helper that starts seeder, backend and frontend
```

## Run it locally

You need JDK 21, Node.js 20+ and a local PostgreSQL instance.

**1. Database and demo data.** The application expects a database named `sAir` on `localhost:5432`.

```bash
cd db-seeder
npm install
node seed.js
```

The seeder truncates and repopulates the tables and creates the four demo accounts below.

**2. API.**

```bash
cd backend
./mvnw spring-boot:run
```

It listens on `http://localhost:8080`.

**3. Portal.**

```bash
cd frontend
npm ci
npm start        # http://localhost:4200
```

A production build is `npm run build`; the output lands in `frontend/dist/frontend/browser`. On Windows, `start.bat` runs all three steps.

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

- **A real JWT signing secret is committed** in `backend/src/main/resources/application.properties`. Rotate it and supply it through the environment (`JWT_SECRET` maps onto `jwt.secret` through Spring Boot's relaxed binding) before deploying.
- **The portal hardcodes the API address.** `frontend/src/app/core/services/auth.service.ts` points at `http://localhost:8080/api/v1/auth`, and the other services follow the same pattern; there is no environment file to switch it per deployment.
- **No backend tests, no CI.** Nothing runs on push.
- **Screens need the API.** The landing and home screens load their content from the API, so with the backend down they stay mostly empty. The screenshot above is the login screen, which renders on its own.
- **No database migrations.** The schema comes from the JPA entities.

## Author

Youssef Hassan.

## License

MIT, see [LICENSE](LICENSE).
