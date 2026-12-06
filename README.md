# Connect your accounts

Before we can advise a new client, we need a recent statement from every provider they hold money with. This project is the onboarding screen where the client gets that done, and the service behind it.

The whole screen answers one question: **"Am I ready to submit?"** The client adds the providers they hold, uploads a statement for each, and can submit only when every account has a current statement.

| Folder or file | What it is |
|---|---|
| `backend/` | Java 25, Spring Boot 4, Gradle (Kotlin DSL), PostgreSQL. The API and every business rule. |
| `frontend/` | React, TypeScript, Vite. The screen. |
| `mise.toml` | Pins the Java and Node versions and defines the project tasks. |
| `compose.yaml` | The backend and PostgreSQL as containers. |
| `NOTES.md` | Assumptions, key decisions, trade-offs and next steps. |

## Getting started

You need Docker running, because PostgreSQL runs in it for dev and for the tests, and [mise](https://mise.jdx.dev), which installs Java 25 and Node 24.

```sh
mise install          # installs Java 25 (Temurin) and Node 24
mise run install      # npm install, plus the Chromium browser for Playwright
mise run dev          # backend on :8080 and front end on :5173 together
```

Open http://localhost:5173. The API's Swagger UI is at http://localhost:8080/swagger-ui.html.

The backend starts with one client who holds four accounts: Barclays and Fidelity (Uploaded), HSBC (Missing) and Vanguard (Outdated). `mise run dev` starts with a new, seeded database every time, so **restarting the backend resets everything**. `mise run docker` keeps its data in a Docker volume until you run `docker compose down -v`.

### Tasks

| Task | What it does | Without mise |
|---|---|---|
| `mise run install` | Installs front-end dependencies and the Playwright browser | `cd frontend && npm install && npx playwright install chromium` |
| `mise run dev` | Spring Boot on :8080 with a fresh PostgreSQL, and Vite on :5173 proxying `/api` to it | In two terminals: `cd backend && ./gradlew bootTestRun` and `cd frontend && npm run dev` |
| `mise run test` | Backend tests, Vitest, and Playwright with a stubbed API | `cd backend && ./gradlew test`, then `cd frontend && npx vitest run && npm run test:integration` |
| `mise run e2e` | Playwright in a real browser against the real Java app | `cd frontend && npm run test:e2e` |
| `mise run docker` | Builds the backend image and runs it on :8080 with PostgreSQL | `docker compose up --build` |
| `mise run format` | Formats the backend (Spotless) and the front end (Prettier). CI fails on unformatted code | `cd backend && ./gradlew spotlessApply`, then `cd frontend && npm run format` |

Without mise you need Docker, Node 24 and any JDK from 17 up. Gradle downloads Java 25 on the first run if your machine doesn't have it.

## Features

- **Add providers** from a searchable list of our catalogue. Providers you already hold never appear in it.
- **Upload or replace a statement** by typing its file name and the date printed on it. There is no real file handling.
- **Remove a provider.** If it has a statement, you're asked to confirm first.
- **Filter** the list by status to see what still needs attention.
- **Submit** is enabled only when every account is Uploaded. The screen lists what is still in the way, and becomes read-only once you submit.

## Domain rules

The reasoning behind each rule is in [`NOTES.md`](./NOTES.md). In short:

- An **Account** is the client's holding with one **Provider** from a fixed catalogue. A client has at most one Account per Provider.
- An Account has at most one **Statement**: a file name and the date printed on the document. Uploading again replaces it.
- Every Account has one **Status**: **Missing** (no statement), **Uploaded** (dated no more than 3 calendar months ago) or **Outdated** (older than that).
- Status is worked out on every read, never stored, because a statement goes out of date simply as time passes.
- A statement date in the future is rejected. An old one is accepted and shown as Outdated.
- The client can **submit** only when there is at least one account and none is Missing or Outdated. After that nothing can change.
- "Today" is the UTC date, on the server and in the browser.

## Architecture

```
Browser ──► Vite dev server (:5173) ──/api──► Spring Boot (:8080) ──► PostgreSQL
```

- **The server is the only authority on the rules.** It works out every Status and re-checks everything on submit, however the request was made.
- **The front end only displays.** It never applies the 3-month rule itself.
- **Every change returns the whole list**, in the same `{ submittedAt, accounts }` shape, and the screen replaces what it shows.
- **Flyway owns the schema.** The tables and the provider catalogue are migrations applied at start-up. So is the demo client, so Flyway adds it once, to a new database.
- **PostgreSQL comes from Testcontainers** in `mise run dev`, the tests and CI, and from `compose.yaml` in `mise run docker`.

The backend (`backend/src/main/java/com/ytree/accountmanagement/`) is laid out by layer, with dependencies pointing towards the domain:

| Package | Role |
|---|---|
| `domain` | The `Client`, `Account` and `Provider` entities, the Statement and Submission values, the `AccountSummary` projection, the repositories and the domain exceptions. Holds the rules about one object and knows nothing about HTTP. |
| `service` | The use cases, one transaction each. A change locks the client's row, checks the client has not submitted, then finds the account it changes or answers not found. Adding checks one Account per Provider with a query. |
| `controller`, `model` | The HTTP endpoints and the JSON request and response records. |
| `exception` | Turns each domain exception into a problem detail with its status. |
| `configuration` | The UTC clock, OpenAPI, strict JSON and request ids. |

The front end (`frontend/src/`) keeps concerns apart:

| Folder | Role |
|---|---|
| `api/` | The HTTP client and one class per resource. |
| `accounts/` | The screen: hooks for state, pure functions for the readiness rules, and components that only render. |
| `ui/` | Small shared building blocks such as `Button` and `Modal`. |
| `lib/` | Date helpers and the statement age limit shown in hints. |

## API

The full reference is the Swagger UI at http://localhost:8080/swagger-ui.html, with the OpenAPI spec at http://localhost:8080/v3/api-docs.

| Method and path | Body | Errors |
|---|---|---|
| `GET /api/providers` | | |
| `GET /api/accounts` | | |
| `POST /api/accounts` | `{ "providerIds": ["monzo", "aviva"] }` | `400` unknown provider or empty list, `409` a provider is already held |
| `DELETE /api/accounts/{id}` | | `400` the id is not a UUID, `404` no such account |
| `PUT /api/accounts/{id}/statement` | `{ "fileName": "hsbc.pdf", "statementDate": "2026-11-30" }` | `400` blank file name, missing or future date, or the id is not a UUID, `404` no such account |
| `POST /api/accounts/submit` | | `422` not ready, with the blockers |

- Every `/api/accounts` endpoint answers `200` with the whole list: `{ submittedAt, accounts }`.
- After a successful submit, every endpoint that changes something answers `409`.
- Errors are [RFC 9457](https://www.rfc-editor.org/rfc/rfc9457) problem details.
- The version is the `API-Version` request header. Without it you get version 1, so a plain `curl` works.
- Every response carries an `X-Request-Id` header, which is also on the request's log lines.

```sh
curl localhost:8080/api/accounts
curl -X POST localhost:8080/api/accounts/submit       # 422 with the seeded data
curl localhost:8080/actuator/health
```

## Testing

```sh
mise run test     # backend, Vitest, Playwright with a stubbed API
mise run e2e      # Playwright against the real Java app
```

| Layer | Where | What it covers |
|---|---|---|
| Backend unit | `backend/src/test/.../domain/`, `service/`, `configuration/` | The 3-month boundary, every domain rule, each use case with the repositories mocked, and "today" as the UTC date |
| Backend repository | `.../domain/*RepositoryTest.java` | `@DataJpaTest` against a real PostgreSQL: the seeded accounts read through the projection, each change read back, and the row lock that makes a second change wait |
| Backend integration (`*IT`) | `.../controller/`, `configuration/`, `exception/` | The whole app through MockMvc with the repositories mocked, so no Docker: one `@Nested` class per endpoint, the JSON contract and every error, request ids and the API docs |
| Backend E2E | `.../e2e/*ControllerE2ETest.java` | One class per controller, one `@Nested` class per endpoint, over real HTTP with a real PostgreSQL: each change read back as stored, submit rejected then accepted then frozen, the catalogue in order |
| Front-end unit | `frontend/src/**/*.test.ts(x)` | Components, hooks and the HTTP client on their own, plus the readiness rules and date formatting |
| Front-end page | `frontend/src/accounts/ConnectAccountsPage.test.tsx` | The whole screen with MSW faking the API |
| Browser integration | `frontend/e2e/*.integration.spec.ts` | A real browser with the API stubbed |
| Browser e2e | `frontend/e2e/*.e2e.spec.ts` | A real browser, Vite and the Java app: one client's onboarding from the seeded statuses to a submission |

CI (`.github/workflows/ci.yml`) runs on every pull request and on pushes to `main`: backend format and tests, front-end format, lint, build and tests, the Playwright e2e, and a check that Docker Compose starts.

## Troubleshooting

- **A task fails straight away mentioning Docker.** Docker isn't running. Start Docker Desktop and try again.
- **`npm run test:e2e` says port 8080 is in use.** Stop `mise run dev` or `mise run docker` first. The e2e test starts its own backend.
- **`mise run docker` shows old data.** Run `docker compose down -v` to delete its volume, and the next start seeds the demo client again.
- **Everything shows as Outdated after a while.** The seed dates are relative to the day its migration ran. Restart `mise run dev`, or reset the Docker volume as above.
