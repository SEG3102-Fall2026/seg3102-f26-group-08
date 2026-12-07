University of Ottawa  
SEG 3102 - Software Design and Architecture - Fall 2026

# The Cairn Hiking Event Management System (CAR-HMS)
Deliverable 3 — Infrastructure and Complete System

## Team 8
Joshua Fong Suk Koon - 300326710 (YongEn0324)  
Alae Kabir - 300357880 (AlaeKabir)  
Sonja Jovic - 300360198 (sonja-jovic)  
Ipinoluwa Hezekiah Shobayo - 300381875 (ipy06)  
Lina EL Yacoubi - 300350357 (LinaElYacoubi)

Submitted to: Boqi Chen  
Date: December 6, 2026

## 2. Executive Summary

This document presents Deliverable 3 of the Cairn Hiking Event Management System (CAR-HMS) for the course instructor, project evaluators and team maintainers. It explains how an Angular user interface, Kotlin/Spring Boot web adapters, session-based security and PostgreSQL persistence integrate with the existing domain and application layers. The report records the architecture justification, implementation assumptions, user-experience design, generative AI contributions and demonstration material used to assess the system.

## 3. Team and Roles

| Member | Assigned Tasks | Share of Work | Estimated Hours |
|---|---|---|---|
| Alae Kabir | **Implementation:** Authentication and authorization, Spring Security, password hashing, Sign In, Sign Out, Register Hiker, Update Hiker, related frontend pages, route guards and contracts. **Documentation:** Authentication, authorization, confidentiality of hiker information and assumptions. **Video:** Assigned use cases, final video editing and uploading. | 20% | 6–8h |
| Sonja Jovic | **Implementation:** PostgreSQL and JPA persistence, repositories, factories, seed data, Trail Usage Report backend and frontend, contract verification, Dockerfiles, Docker Compose and environment configuration. **Documentation:** Cover page, team and roles, concurrency style and justification, deployment diagram and README. **Video:** Docker Compose startup, database persistence after restart and trail usage report generation. | 20% | 6–8h |
| Joshua Fong Suk Koon | **Implementation:** Create Hike, Cancel Hike, related controllers, frontend pages and contracts, Angular foundation, routing, layout, shared components and bonus hiking map feature. **Documentation:** UI wireframe, storyboards and bonus feature design changes. **Video:** Hike creation, cancellation and bonus map demonstration. | 20% | 6–8h |
| Hezekiah Shobayo | **Implementation:** Browse Hikes, Sign Up for Hike, Cancel Sign-Up, filtering, eligibility, waitlist management, related controllers, frontend pages and contracts. **Documentation:** Executive summary and references. **Video:** Hike browsing, filtering, sign-up, waitlisting and waitlist promotion. | 20% | 6–8h |
| Lina El Yacoubi | **Implementation:** NCC trail data adapter, weather and email services, external service fallbacks, Close Hike and Send Hike Reminder schedulers, manual trigger endpoints, admin frontend and contracts. **Documentation:** Unavailability of external services, generative AI declaration and manual trigger instructions for the README. **Video:** Hike closure, reminders and behaviour when the weather service is unavailable. | 20% | 6–8h |
| **Total** | | **100%** | **30–40h** |


## 4. Assumptions

### Authentication and hiker accounts

The following assumptions were made for authentication, registration, and hiker account management:

- A1: Administrator accounts are created and configured by the club outside the hiker registration process.
- A2: Hikers register using an invitation code issued by the club. Each invitation code can only be used once.
- A3: A hiker chooses an email address and password during registration. The email address is used as the account's login identifier.
- A4: Passwords are never stored as plain text. The system stores BCrypt password hashes and verifies passwords through the password-hashing service.
- A5: A signed-in hiker can view and update only their own personal information.
- A6: Only administrators can change a hiker's membership status or record/update their leader certification.
- A7: A registrant under 18 must provide a guardian's name and accept the guardian waiver as part of registration.
- A8: Authentication uses a server-side HTTP session. The user remains authenticated across requests and browser refreshes while the session remains valid, until they sign out or the session expires.
- A9: Each account has a role that determines which protected operations it can access.
- A10: Controllers call application commands for every state change. A few read-only queries (organized hikes, the hike view assembler, trail lookup and the current-user display name) read through domain facades or repositories to assemble web views. We kept these read-side shortcuts for simplicity; no controller modifies state through a repository. Manual job triggers were moved behind the GetHikeJobInfo application query.

### Persistence and reporting

- PostgreSQL stores persistent aggregate state. The JPA records are separate from the domain objects; ordered trail points and hike lifecycle history are stored as JSON text inside their aggregate record. Optional meeting-point coordinates are persisted as nullable columns. Aggregate references use UUIDs.
- The existing `Hike` constructor was extended with an optional initial status so the repository can restore CLOSED, FULL and CANCELLED hikes without replaying operations or emitting domain events. Existing callers default to OPEN. No existing contract semantics were changed.
- Generate Trail Usage Report adds application DTOs and a use-case implementation around the existing ReportingFacade and TrailUsageReportService. A trail must exist and the inclusive end date cannot precede the start date; cancelled hikes are counted separately and excluded from participant totals, following D1 assumption 17.
- Email lookup is case-insensitive. Administrator credentials are stored separately from hiker accounts, following D1 assumptions 1 and 19; the existing environment-based BCrypt override is retained. Development actor-header authentication is disabled. Database uniqueness and an invitation row lock prevent duplicate registration and invitation reuse; both registration writes commit atomically.
- Hike mutations through the shared application-command beans use a database transaction and a hike-row lock to serialize competing sign-ups, cancellations and closure. The local classroom deployment uses one backend instance; email side effects are not part of the database transaction.
- Demo-only seed data is created once, preserving the existing sample accounts, hike IDs and map points, and adding a clearly labelled synthetic trail for reproducible reports. Actual NCC trail records are imported by the NCC adapter. The demo mode and external-service addresses are configurable through environment variables.
- Hibernate schema update is used for this classroom deployment; a production deployment would use controlled database migrations and separately provisioned credentials.

### Hiker participation and related design changes

- Public browsing includes future OPEN and FULL hikes, ordered by start time. FULL hikes remain visible because hikers may join their waitlists. Trail-name matching is partial and case-insensitive; date and difficulty filters are exact.
- The public hike-detail query reuses the browse rules. Past, CLOSED and CANCELLED hikes are unavailable through public details, while the signed-in hiker's private history still shows their saved registrations for those hikes. An unavailable public detail returns HTTP 404 rather than disclosing a hidden record.
- A skill-eligibility badge means that the hike's difficulty is at most one level above the hiker's skill, including lower difficulties. It is not a guarantee of registration: active membership, ownership, deadline, hike status and duplicate-registration rules are checked again when joining. Visitors and administrator-only accounts are not shown a hiker skill verdict.
- Registration ownership is derived from the authenticated session. There is at most one active registration per hiker and hike; a cancelled record is retained, and registering again creates a new record with a new place in the queue if the hike is full. Missing and other hikers' registration IDs receive the same cancellation HTTP 404 response to avoid revealing whether a private registration exists.
- Joining and cancelling require the current instant to be strictly before the registration deadline; equality is rejected. Cancellation is also rejected for CLOSED or CANCELLED hikes. Inactive members can still read their history and cancel an otherwise cancellable registration; the active-membership restriction applies to joining.
- Cancelling a confirmed registration promotes the first waitlisted registration and renumbers the remaining queue. Cancelling a waitlisted registration only closes the gap. Promotion updates the existing record, preserving its original sign-up time. A FULL hike reopens when a confirmed place is released and there is nobody to promote. The shared hike-row transaction described in section 5.2 protects these changes from competing requests.
- `HikeListing` and `BrowseHikeResultDto` were extended with trail identity, structured meeting-point coordinates, capacity and status so browse/details can reuse the existing map component and show accurate availability. `BrowseHikes.hikeDetails` adds public detail lookup without putting repository access in a controller. Browse maps load on demand; details use the same map component, with the trail start as the fallback when no meeting point was chosen.
- `ListMySignUps`, its implementation and `MySignUpDto` were added for the private history query. The existing JPA hiker lookup was exposed through `SignUpRepository.findByHikerId`, including the in-memory test implementation. The response keeps registration status separate from hike status and supplies public-detail availability and a cancellation-unavailability explanation.
- The registration and cancellation facades now report typed, framework-independent rejection reasons. Detailed application methods (`registerForHike` and `cancelRegistration`) support precise HTTP errors; the original UUID-or-null registration and Boolean cancellation methods remain available for existing contracts. `SignUp.cancellationRejection` shares the status/deadline decision between the query and mutation, preventing inconsistent UI rules. No Spring or HTTP types were introduced into the domain or application layers.
- Confirmation, waitlist and promotion email attempts are best effort: failures are logged without undoing participation changes. Public details currently scan the small classroom browse result; a larger catalogue would need a targeted lookup rather than treating this shortcut as a scalable query design.

### External services, scheduled jobs and trail data

- Manual reminders (option b): the only domain change is an optional `manual` flag on `SendHikeReminderDto`, passed to `NotificationFacade.prepareHikeReminder(hikeId, manual = false)`. The D2 rule only allows a reminder exactly 24 hours before the start (to the minute), so an administrator could never trigger one by hand. When `manual` is true, the timing rule is replaced by "the hike has not started yet"; the hike must still not be cancelled and no reminder may already be recorded. The default is false, so the scheduler and the existing D2 contract behave exactly as before.
- The scheduler runs every minute in club time (America/Toronto). It closes OPEN and FULL hikes whose registration deadline has passed, and asks for reminders for non-cancelled hikes starting about 24 hours later; the domain checks the exact minute and prevents duplicates. If the backend is not running at that minute, that hike's automatic reminder is missed; an administrator can still send it by hand. One hike failing does not stop the others.
- Both the scheduler and the manual triggers only call the Close Hike and Send Hike Reminder application commands, under the same hike-row lock as the other hike changes. A hike closed by the scheduler or by an administrator's manual trigger is recorded as closed by "System", as in D1.
- A manual close follows the same rule as the scheduled one: it is refused until the registration deadline has passed.
- NCC trail replication: the published NCC "Paths and Trails" layer is downloaded as GeoJSON (WGS84) and bundled with the backend. Only features with `HIKING = Y` are kept. Features with the same `TRAIL_NAME` form one trail; its route is the longest single segment, reduced to at most 200 evenly spaced points (the first point stays the starting point). Difficulty mapping: Easy → Beginner, Moderate → Intermediate, Difficult → Advanced, Most Difficult → Expert; a trail takes the hardest known difficulty of its segments, and Unknown becomes Intermediate. Season comes from `SEASON` (Year-Round, Summer, Winter); Unknown or No Season is treated as year-round. Unnamed and "N/A" features are skipped.
- The import is idempotent: trails are matched by name, new ones are created with the trail factory and existing ones are updated in place, keeping their identifiers so existing hikes still refer to them. The sample trails used by the demo seed keep their own names and are not changed.
- The weather forecast uses the daily rain, showers and snowfall totals for the hike date at the trail's starting point. Snowfall above zero gives a snow warning; otherwise rain or showers above zero give a rain warning.

## 5. Architecture Justification

### 5.1 Quality Attributes

#### Authentication and authorization

CAR-HMS uses Spring Security to authenticate users and enforce authorization rules on backend endpoints. Users sign in with their email address and password. Passwords are protected using BCrypt through the injected password-hashing service; plain-text passwords are not stored.

The application uses session-based authentication. Following a successful login, the authenticated security context is associated with the user's HTTP session. This allows authentication to be maintained across subsequent requests and browser refreshes while the session remains valid. Signing out invalidates the session.

Authorization is role-based. Public access is provided for the required browsing and hiker-registration functionality, while account-management and other protected operations require authentication and the appropriate role. Hikers can update their own personal information. Membership-status and leader-certification changes are restricted to administrators. Other team members' endpoint requirements must be reflected in the corresponding security rules.

The backend obtains the current actor from the authenticated security context rather than trusting a hiker identity supplied by the frontend. Unauthenticated requests are rejected with HTTP 401, while authenticated users who lack the required role are rejected with HTTP 403.

#### Confidentiality of hiker information

Hiker information is protected through authentication, role-based authorization, and ownership checks. A hiker's profile operations use the identity associated with the authenticated session, preventing the user from selecting another hiker's account simply by changing an identifier in a request.

Only administrators can perform membership-status and certification updates. These permissions are enforced by the backend; hiding administrative controls in the frontend is not treated as a security boundary.

Passwords are stored as BCrypt hashes rather than plain-text values. Hiker profile responses contain the information needed by the frontend and do not expose password hashes. Together, these measures restrict access to hiker information and account-management operations according to the user's identity and role.

#### Unavailability of external services

CAR-HMS depends on three external services: the Open-Meteo weather forecast, an SMTP email server and the NCC open data on trails. None of them is needed for the system to start or for a hiker to sign up, and a failure in one of them never undoes a change to a hike or a sign-up.

- **Timeouts.** Every outgoing call has a connect timeout and a read timeout (3 seconds by default, `EXTERNAL_TIMEOUT_MS`). SMTP also has a write timeout. A slow service therefore cannot hold a request or a scheduled job for long.
- **Weather.** Any failure of the weather service (wrong address, timeout, HTTP error, unexpected answer, date outside the forecast range) is reported to the domain as "forecast unavailable". The Weather Forecasting facade logs it and returns no warning, so the reminder is still sent, just without a rain or snow warning (D1 use case 11). The hiker sees a normal reminder that says no weather warning is available.
- **Email.** Sign-up, waitlist, promotion and hike-cancellation emails are sent after the database change. If sending fails, the failure is logged and the sign-up or cancellation is kept. For reminders, every attempt is recorded; a failed send is recorded as `FAILED` and the other hikers still receive theirs. When no SMTP server is configured (`SMTP_HOST` empty), emails are written to the backend log instead, so `docker compose up` works without any email account.
- **NCC trail data.** The trail catalogue is a local copy (replication) of the NCC "Paths and Trails" open data. A copy is bundled with the backend and imported at startup; when `NCC_URL` is set, that address is tried first and the bundled copy is used if it fails. Browsing hikes, creating hikes and drawing trail maps only read the local copy, so they keep working when the NCC site is down. If the import itself fails, startup continues with the trails already stored.
- **Configuration.** The weather URL, NCC URL, SMTP host, port, credentials and sender, and the timeout are environment variables (`.env.example`). Credentials are only kept in the untracked `.env` file.
- **What the user sees.** Normal pages are never blocked. The only visible effect is a reminder without a weather warning, or an email that does not arrive. In the administrator's Scheduled jobs page, a manual reminder still reports that it was sent; delivery and forecast problems are visible in the backend log.

### 5.2 Concurrency Style

The application uses a single-page application (SPA) style. Angular runs in the user's browser and manages presentation, routing, form validation and asynchronous HTTP requests. The Spring Boot server exposes the use cases through a web API and remains responsible for authorization, domain rules and data persistence. This separates the UI from business logic and allows users to interact with the application without reloading the entire page for each operation.

Multiple users can send independent requests to the backend concurrently. The server maintains the authoritative state in PostgreSQL. Registration uses a database transaction with a pessimistic invitation-row lock so two requests cannot use the same invitation. For changes to an existing hike, the application-command adapters share a transaction and lock on that hike record, serializing competing capacity, waitlist and lifecycle updates while allowing unrelated hikes to be processed concurrently. Browse and report queries derive their results from the saved aggregates rather than maintaining separate mutable copies. The browser does not directly access the database.

### 5.3 Deployment

Docker Compose runs three services: Nginx serving the compiled Angular frontend on port 4200, a Kotlin/Spring Boot backend on port 8081, and PostgreSQL. The browser sends same-origin API requests to Nginx, which forwards them to the backend over the private Compose network. The backend accesses PostgreSQL via JDBC/JPA. PostgreSQL uses a named volume so data remains available when the application containers restart. The backend waits for PostgreSQL's health check before starting. For local development, PostgreSQL is also exposed on the host loopback interface only. Weather, email and NCC service configuration is provided through environment variables.

```mermaid
flowchart LR
    Browser[User browser]
    subgraph Compose[Docker Compose network]
        Frontend[Frontend container<br/>Nginx + Angular SPA]
        Backend[Backend container<br/>Kotlin + Spring Boot]
        Database[(PostgreSQL container)]
        Volume[(carhms_data named volume)]
        Frontend -->|HTTP API /api port 8081| Backend
        Backend -->|JDBC / JPA| Database
        Database --- Volume
    end
    Browser -->|HTTP localhost:4200| Frontend
    Backend -->|Trail import| NCC[NCC trail data]
    Backend -->|Forecast requests| Weather[Weather service]
    Backend -->|SMTP| Email[Email service]
```

The deployment follows clean architecture by placing database records, repository adapters, framework configuration and HTTP controllers in infrastructure. Domain and application code remain independent of JPA, Spring and the web API; the composition root injects implementations of their existing ports.

## 6. User Experience Design

### Wireframe

All pages share the same layout: a top bar with the navigation and account menu, a page header, the main content and a footer. The nav links change depending on the user's role. The wireframe shows Browse hikes for a signed-in hiker.

![Wireframe](diagrams/d3-ux/wireframe-layout.png)

### Storyboards

Frames with an outlined number (like 2a) are alternative outcomes.

#### Sign In

![Sign In storyboard](diagrams/d3-ux/storyboard-sign-in.png)

#### Sign Out

![Sign Out storyboard](diagrams/d3-ux/storyboard-sign-out.png)

#### Create Hike

![Create Hike storyboard](diagrams/d3-ux/storyboard-create-hike.png)

#### Sign Up for Hike

![Sign Up for Hike storyboard](diagrams/d3-ux/storyboard-sign-up-for-hike.png)

## 7. Generative AI Declaration

Alae Kabir: I used ChatGPT (GPT-6) to help implement the Security and Hiker Account Management functionality. I asked it to follow the existing project structure and application contracts, and to help implement Spring Security, email and password authentication, session management, BCrypt password hashing, and authenticated actor resolution. I also used it to implement hiker registration, personal information updates, administrator-only membership status and certification updates, and the corresponding Angular login, registration, profile, and administrator pages. I reviewed and tested the generated code, resolved compilation and integration issues, and verified the implementation by running `.\gradlew test` successfully and manually testing registration, login, session persistence, profile updates, membership status changes, certification updates, and role-based access restrictions.

Lina El Yacoubi: I used Claude Code (Claude Opus 5.5, `claude-opus-5-5`) to help implement the external services, scheduled jobs and NCC trail data. I defined the constraints it had to follow (adapters behind the existing D2 ports, no Spring code in the domain and application layers, scheduler and admin endpoints calling only the Close Hike and Send Hike Reminder commands, credentials only in environment variables) and chose the design: Open-Meteo, a log-only email fallback, replication of the NCC open data, and a `manual` flag for admin-triggered reminders. Within these constraints, it generated most of the weather, email and NCC adapters, the `@Scheduled` jobs, the admin trigger endpoints and Angular page and test. I reviewed the changes and verified them by running `./gradlew test`, `npm run build` and `docker compose up --build` and by manually testing hike closure, reminders with a weather warning and the fallback with an invalid weather URL.

Ipinoluwa Hezekiah Shobayo: I used Pi coding agent (version 1.5.2), with the session-reported model identifier `gpt-6.1-sol`, to assist with hiker participation. I asked it to inspect and reuse the existing clean-architecture layers, authentication, persistence, domain rules and shared map/UI components, then implement public browsing and filters, details and skill eligibility, confirmed/waitlisted registration, private sign-up history, and cancellation with FIFO promotion. I reviewed the changes at milestone checkpoints before committing them. It also asisted with test drafts. Verification used failing-then-passing feature tests, existing Cucumber contracts, database-backed HTTP tests, frontend tests and production builds.

Joshua Fong Suk Koon: I used Claude (Opus 5.5) to help implement Create Hike, Cancel Hike, the Angular skeleton and the bonus map, following our existing layers and contracts. I also used it to draw the wireframe and storyboards and draft the UX and Bonus sections. I checked the results by running the tests and testing the pages manually with Docker Compose.

Sonja Jovic: I used ChatGPT (GPT-6.2) to help with the implementation of my code. This included database persistence, trail usage reporting, Docker deployment and documentation. I verified the implementation by running the Gradle tests, Cucumber contracts, Angular build, Docker Compose, and manually testing report generation and database persistence.


## 8. Demonstration

The complete CAR-HMS system demonstration video is available at the following link:

[CAR-HMS – Deliverable 3 Demonstration Video](https://drive.google.com/file/d/1EnaPRea6lokwaLnddFqXJfc71YAZ0i2g/view?usp=sharing)

## 9. References

1. University of Ottawa, SEG 3102, Fall 2026. *Deliverable 3: Infrastructure and complete system*. Course handout, due December 6, 2026. Requirements for the report, implementation, demonstration and optional hiking-map feature.
2. Team 8. [*CAR-HMS Deliverable 1*](deliverable-1.md). Project assumptions and use-case requirements.
3. Team 8. [*CAR-HMS Deliverable 2*](deliverable-2.md). Existing domain/application design and use-case contracts.
4. Angular team. [*Angular documentation*](https://angular.dev/), including [HTTP testing](https://angular.dev/guide/http/testing). Frontend components, reactive state, routing and HTTP verification.
5. Spring team. [*Spring Boot 3.3 Reference Documentation*](https://docs.spring.io/spring-boot/3.3/reference/index.html). Backend configuration and infrastructure integration; the project declares Spring Boot 3.3.5 in `build.gradle.kts`.
6. Spring Security team. [*Authentication Persistence and Session Management*](https://docs.spring.io/spring-security/reference/servlet/authentication/session-management.html). Server-side security-context and session mechanisms.
7. PostgreSQL Global Development Group. [*PostgreSQL 16: Explicit Locking*](https://www.postgresql.org/docs/16/explicit-locking.html). Database locking context for serialized hike mutations.
8. Docker. [*Docker Compose documentation*](https://docs.docker.com/compose/). Multi-container application configuration and operation.
9. Leaflet. [*Leaflet API Reference*](https://leafletjs.com/reference.html). Existing infrastructure/UI map adapter integration.
10. LLM Guidelines for Software Engineering. [*Declare Usage*](https://llm-guidelines.org/guidelines/declare-usage/). Guidance for disclosing AI tools, their role and verification.

## Bonus Feature: Hiking Map

| Change | Reason |
|---|---|
| Added an optional `MeetingPoint` (latitude, longitude) to `Hike` | The organizer needs to record where the group meets. If none is picked, the trail's starting point is used. |
| Added `meetingPoint` to `CreateHikeDto` | To pass the organizer's choice from the UI to the domain. |
| Added 3 scenarios to `create_hike.feature`: with a meeting point, without one, and invalid coordinates | The createHike contract changed, so it needs to cover the new cases. |
| Map code goes through a `MapProvider` interface, and Leaflet is only used in one adapter file | Changing the map provider only changes that adapter. |
| Trail route shown on a map wherever a trail appears | New members don't know where the trails are. |
| Meeting point picker added to the Create Hike form | The organizer picks the meeting point on the map. |

The domain and application layers only store coordinates and don't know about the map provider.
