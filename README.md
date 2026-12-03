# SEG 3102 CAR-HMS project: Group 08

## Project overview
This repository holds the group's work on the Cairn Hiking Event Management System (CAR-HMS), which helps the Cairn Hiking Club manage hikes, hiker registrations, waitlists and notifications.

For more information about the CAR-HMS, please consult the initial requirements document (CAR-Req-01).

## Run Deliverable 3 (Docker Compose)

Requires Docker Desktop / Docker Engine with Compose. From the repository root:

```sh
docker compose up --build
```

Open http://localhost:4200. Backend: http://localhost:8081. Compose starts PostgreSQL, the backend, and Angular served by Nginx. PostgreSQL data is stored in the `carhms_data` named volume. `docker compose down` stops services without removing data; avoid `down -v` unless you intentionally want to erase the demo database.

### Demo accounts

With the default local Compose demo seed, all of these accounts use `abcd1234`:

| Role | Email |
|---|---|
| Admin | admin@cairn.example |
| Organizer | organizer@cairn.example |
| Organizer | organizer2@cairn.example |
| Hiker | hiker@cairn.example |
| Hiker | dana@cairn.example |
| Hiker | evan@cairn.example |

Unused invitation codes: `CARHMS-2026-DEMO`, `CARHMS-2026-DEMO-2`. `DEMO-USED` is already used. Invitations are single-use and never reset on restart.

The default demo credentials are for local classroom testing only. Set `DEMO_SEED=false` and provision your own credentials for non-demo use. An optional `CARHMS_ADMIN_PASSWORD_HASH` BCrypt override is supported and persisted to the administrator record at startup. Copy `.env.example` to `.env` for Compose overrides; quote BCrypt hashes with single quotes so `$` characters are preserved. Never commit `.env`.

### Local development without frontend/backend containers

Start only the database:

```sh
docker compose up -d db
```

Use Java 21 and a Node version satisfying `frontend/package-lock.json` (Node 24.15+ recommended). From the repository root, in PowerShell:

```powershell
$env:DEMO_SEED = "true"
.\gradlew.bat bootRun
```

Or in a Unix shell: `DEMO_SEED=true sh ./gradlew bootRun`. In another terminal:

```sh
cd frontend
npm ci
npm start
```

Open http://localhost:4200. The proxy defaults to port 8081; override `API_URL` if needed. The database URL, credentials and service endpoints are configurable with environment variables in `.env.example` (export them explicitly for non-Compose runs).

### Tests

```powershell
.\gradlew.bat test
.\gradlew.bat hikerContracts adminAndBrowseContracts
```

On Unix use `sh ./gradlew test hikerContracts adminAndBrowseContracts`. Cucumber contracts keep their in-memory test stubs; persistence and HTTP integration tests use H2 in PostgreSQL compatibility mode. Also run `npm run build` and `npm test` in `frontend`.

### Trail usage report and persistence demo

Sign in as admin, choose **Reports** from the navigation, select `Demo Trail (synthetic)`, and select dates from 14 days before the first startup to 14 days after it. Expected fresh-seed results: 4 hikes, 1 cancellation, 4 confirmed participants. Create or modify a record, then run `docker compose down` followed by `docker compose up -d` and verify the change remains.

### Manual scheduled jobs

<!-- Person 5: replace this placeholder with actual Close Hike and Send Hike Reminder trigger URLs/UI steps once merged. -->
The manual trigger endpoints and UI are not in the current repository snapshot. Person 5 will provide the final steps and external service configuration.

## Project structure

- `src/main` holds the application code.
- `src/test` holds the tests and the use-case contracts.
- `docs` holds the deliverable reports.

## Deliverables

- [Deliverable 1 - Requirement Analysis](docs/deliverable-1.md)
- [Deliverable 2 - Domain and Application](docs/deliverable-2.md)
- [Deliverable 3 - Infrastructure](docs/deliverable-3.md)

## Team members

| Name | GitHub username |
|---|---|
| Sonja Jovic | sonja-jovic |
| Lina EL Yacoubi | LinaElYacoubi |
| Alae Kabir | AlaeKabir |
| Ipinoluwa Hezekiah Shobayo | ipy06 |
| Joshua Fong Suk Koon | YongEn0324 |
