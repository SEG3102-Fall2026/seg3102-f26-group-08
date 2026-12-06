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

The backend runs both jobs automatically every minute (club time, America/Toronto): hikes are closed once their registration deadline has passed, and reminders are sent 24 hours before a hike starts. You can also run them by hand.

**From the UI.** Sign in as `admin@cairn.example`, choose **Triggers** in the navigation (http://localhost:4200/admin/triggers). Each hike has **Close now** and **Send reminder** buttons; the result message says what happened or why the action was refused.

**From the API** (administrator session required):

```
POST http://localhost:8081/api/admin/jobs/close-hike/{hikeId}
POST http://localhost:8081/api/admin/jobs/send-reminder/{hikeId}
```

Both return `{"hikeId", "action", "performed", "message"}`. A manual reminder can be sent at any time before the hike starts, but only once per hike. A manual close is refused until the registration deadline has passed.

**Watch a hike close by itself.** Sign in as `organizer@cairn.example`, create a hike on any trail starting tomorrow, with the registration deadline set to a few minutes from now. Wait until the deadline passes: within a minute the backend log shows `[scheduler] Closed hike ...` and **Triggers** / **All hikes** show it as Closed. (Or press **Close now** after the deadline.)

**See the emails.** With `SMTP_HOST` empty (the default), every email is written to the backend log: `docker compose logs -f backend`. To receive real emails, create a free Mailtrap sandbox inbox and put its SMTP settings in `.env` (`SMTP_HOST=sandbox.smtp.mailtrap.io`, `SMTP_PORT=2525`, `SMTP_USER`, `SMTP_PASSWORD`, optional `SMTP_FROM`), then restart the backend as below.

**Weather service unavailable.** Edit `.env` and set a bad address, for example `WEATHER_URL=http://weather.invalid/v1/forecast`, then restart only the backend:

```sh
docker compose up -d --build backend
```

Send a reminder from **Triggers**. It is still sent, without a weather warning, and the backend log shows `Weather forecast unavailable`. Remove the line (or restore `https://api.open-meteo.com/v1/forecast`) and run the same command to go back.

**NCC trails.** At startup the backend imports the NCC "Paths and Trails" hiking trails from the copy in `src/main/resources/ncc/ncc-trails.geojson` (or from `NCC_URL` first, when set). The log shows `NCC trail import from ...: N hiking trails read, ... created, ... updated`.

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
