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

<!-- Person 4: complete this section. -->

## 3. Team and Roles

The following table records the assigned responsibilities for Deliverable 3. Confirm the names against the final role assignments and enter actual contributions and hours after integration. Person 2 is confirmed by the team assignment; Persons 1 and 3 match the merged Git history. Persons 4 and 5 still need confirmation.

| Member | Assigned tasks | Share of work | Hours |
|---|---|---|---|
| Alae Kabir (Person 1) | Security and hiker accounts; Sign In, Sign Out, Register Hiker, Update Hiker; related frontend; authentication/authorization and confidentiality; assumptions collection; final video editing and link. | TBD | TBD |
| Sonja Jovic (Person 2) | PostgreSQL/JPA persistence adapters and factories, database configuration and seed data, Generate Trail Usage Report backend and frontend, Docker Compose and Dockerfiles, README, cover page and roles, concurrency and deployment justification, deployment diagram, persistence/report demonstration. | TBD | TBD |
| Joshua Fong Suk Koon (Person 3) | Create Hike and Cancel Hike; Angular foundation; bonus map; UI wireframe and storyboards; bonus design changes and demonstration. | TBD | TBD |
| Lina EL Yacoubi (Person 4; confirm) | Browse Hikes, Sign Up for Hike, Cancel Sign-Up; related frontend; executive summary and references; participation demonstration. | TBD | TBD |
| Ipinoluwa Hezekiah Shobayo (Person 5; confirm) | NCC trail importer, weather and email adapters, Close Hike and Send Hike Reminder schedulers and manual triggers; external-service availability and AI declaration; scheduler demonstration. | TBD | TBD |

## 4. Assumptions

<!-- Person 1 collects the assumptions from everyone. Person 2 proposed entries: -->

- PostgreSQL stores persistent aggregate state. The JPA records are separate from the domain objects; ordered trail points and hike lifecycle history are stored as JSON text inside their aggregate record. Optional meeting-point coordinates are persisted as nullable columns. Aggregate references use UUIDs.
- The existing `Hike` constructor was extended with an optional initial status so the repository can restore CLOSED, FULL and CANCELLED hikes without replaying operations or emitting domain events. Existing callers default to OPEN. No existing contract semantics were changed.
- Generate Trail Usage Report adds application DTOs and a use-case implementation around the existing ReportingFacade and TrailUsageReportService. A trail must exist and the inclusive end date cannot precede the start date; cancelled hikes are counted separately and excluded from participant totals, following D1 assumption 17.
- Email lookup is case-insensitive. Administrator credentials are stored separately from hiker accounts, following D1 assumptions 1 and 19; the existing environment-based BCrypt override is retained. Development actor-header authentication is disabled. Database uniqueness and an invitation row lock prevent duplicate registration and invitation reuse; both registration writes commit atomically.
- Hike mutations through the shared application-command beans use a database transaction and a hike-row lock to serialize competing sign-ups, cancellations and closure. The local classroom deployment uses one backend instance; email side effects are not part of the database transaction.
- Demo-only seed data is created once, preserving the existing sample accounts, hike IDs and map points, and adding a clearly labelled synthetic trail for reproducible reports. Actual NCC trail records are imported by the NCC adapter. The demo mode and external-service addresses are configurable through environment variables.
- Hibernate schema update is used for this classroom deployment; a production deployment would use controlled database migrations and separately provisioned credentials.

## 5. Architecture Justification

### 5.1 Quality Attributes

<!-- Person 1: authentication, authorization and confidentiality. Person 5: external-service unavailability. -->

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

<!-- Person 3: merge the existing docs/d3-ux-and-bonus.md wireframes and storyboards here. -->

## 7. Generative AI Declaration

<!-- Person 5: combine declarations. Person 2 draft is supplied separately in the handoff; verify and update based on the actual review/testing. -->

## 8. Demonstration

<!-- Person 1: insert final video link. -->

## 9. References

<!-- Person 4: complete references. -->

## Bonus Feature: Hiking Map

<!-- Person 3: include if implemented; otherwise remove this optional section. -->
