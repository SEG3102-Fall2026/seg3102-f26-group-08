University of Ottawa
SEG 3102 - Software Design and Architecture - Fall 2026

# The Cairn Hiking Event Management System (CAR-HMS)
Deliverable 2 

## Team 8
Joshua Fong Suk Koon - 300326710 (YongEn0324)
Alae Kabir - 300357880 (AlaeKabir)
Sonja Jovic- 300360198 (sonja-jovic)
Ipinoluwa Hezekiah Shobayo - 300381875 (ipy06)
Lina EL Yacoubi - 300350357 (LinaElYacoubi)

Submitted to: Boqi Chen
Date: November 8, 2026


## 1. Executive Summary

This document presents the domain design and implementation approach for the Cairn Hiking Event Management System (CAR-HMS).It is intended for the course instructor, teaching assistants and project team. It covers the domain models, tactical design decisions and Level 1 and Level 2 use case realizations for hiker management, hike browsing and lifecycle, registrations, waitlists and reminders, together with the Kotlin implementation and executable Cucumber contracts described by Deliverable 2.

## 2. Team and Roles

| **Member**                 | **Tasks** |
|----------------------------|---|
| Lina El Yacoubi            | **Section 5 + Code:** Register Hiker; Update Personal Information<br><br>**Section 1:** Executive Summary<br>**Section 2:** Team Roles<br><br>**Section 4:** HikerandOrganizerManagement |
| Sonja Jovic                | **Section 5 + Code:** Update Membership Status; Record Leader Certification; Browse Hikes<br><br>**Section 4:** TrailCatalog, Reporting, WeatherForecasting |
| Ipinoluwa Hezekiah Shobayo | **Section 5 + Code:** Create Hike; Close Hike; Cancel Hike<br><br>**Section 4:** SignUpandWaitlistManagement, NotificationsandReminders, HikeManagement |
| Alae Kabir                 | **Section 5 + Code:** Sign Up for Hike; Cancel Sign-Up<br><br>**Section 4:** HikeDiscoveryandMatching, AuthenticationandAuthorization |
| Joshua Fong Suk Koon       | **Section 5 + Code:** Send Hike Reminder<br><br>**Section 6 + 7:** AI Declaration + References<br>**Code:** Completed Sign Up for Hike and Cancel Sign-Up steps and stubs; fixed shared-step conflicts<br>**Bonus:** Continuous Integration<br>Ensure all contracts pass together using ./gradlew test |
| Everyone                   | **Section 3:** Assumptions |

## 3. Assumptions and Design Choices

- We assume that HikerFacade coordinates registration and personal information update and that invitation records are managed within the same module. The implementation extends the shared Hiker aggregate, which stores email and password hash, and preserves the existing membership, certification and browsing behaviour.

- Hiker and Invitation are separate aggregate roots. Hiker contains PersonalInformation and WaiverAcceptance value objects. Invitation is identified by its code.

- Password hashing uses an injected service. Registration time comes from an injectable application clock. A person aged exactly 18 is an adult. A minor must provide a guardian name and guardian waiver acceptance in addition to their own waiver acceptance following the supplied registration scenarios.

- Creating the hiker and marking the invitation used happen within one RegistrationTransaction. If either save fails, both changes are rolled back. Domain events are emitted only after successful completion. This behavior is verified using an in-memory test stub.

- Personal information updates identify the target from the trusted authenticated actor. Expired or suspended membership does not prevent the update. The notes in the diagrams describe processing and state changes; they are not additional method calls. Method and event names were chosen for this design.

- Trail difficulty and hiker skill use the same four-level scale: BEGINNER, INTERMEDIATE, ADVANCED and EXPERT. Trail seasons are defined as summer (May 1–October 31), winter (November 1–April 30), or year-round.

- Trail usage reports are generated from existing hike and sign-up data. Cancelled hikes count toward total hikes but do not contribute confirmed participants. Reporting periods include both their start and end dates.

- Weather forecasts use the trail's starting point. Rain and snow generate warnings, while unavailable forecasts or no precipitation result in no warning. Weather forecasting does not prevent a hike reminder from being sent.

- Browse Hikes displays upcoming OPEN and FULL hikes matching the search criteria, sorted by start time. Hikes up to one difficulty level above a hiker's skill are considered eligible. Visitors are not eligible, but all matching hikes remain visible regardless of eligibility.

- Send Hike Reminder sends reminders only when the hike starts exactly 24 hours after the application clock, compared to the minute. If the hike or its trail cannot be found, no reminder is prepared and the command returns false. If the email service fails for one recipient, that attempt is recorded with status FAILED and the remaining recipients still receive their reminders.

- EmailService is called by the application layer. Email is an outside service, and the spec puts outside services in application.services. If the domain called EmailService, the domain would depend on the application layer, which is the wrong direction. So SendHikeReminderApplication sends the emails, and the domain only decides who gets one and what goes in it.

- One HikeReminder and one HikeReminderSent per recipient. In 4.7, HikeReminder has hikerId and status, so each reminder belongs to one hiker. This lets us record whether each email worked or failed on its own. “System” isn’t stored in the reminder. It goes in the event as the actor that sent it.

- NotificationFacade is split into prepareHikeReminder and recordReminder. The emails are sent in the application layer, between the two calls. prepareHikeReminder does the checks and returns who to email and with what warning, or null if the reminder can’t be sent. recordReminder then saves the result for each hiker after their email is attempted.

- Duplicate check. If any reminder is already recorded for a hike, existsForHike returns true and the command returns false. A failed attempt also counts, so the reminder is never sent a second time for the same hike.

- Sign-up emails are sent by the application layer. This works the same way as the reminder: the domain saves the sign-up first, then SignUpForHikeApplication sends either a confirmation email or a waitlist-position email through SignUpEmailService. If the email fails, the sign-up is still kept and the failure is logged. A failed email is a delivery problem, not a reason to undo a valid sign-up.

- Only the hike’s own organizer is rejected. An organizer is already responsible for the hike they lead, so signing up for it would take a spot from someone else and count them twice. On someone else’s hike they are just a normal hiker, so there is no reason to block them.

- Waitlist positions shift up. Positions have to stay in order with no gaps (1, 2, 3, …). That way, “first on the waitlist” always means position 1, and promotion on cancel picks the right person. Without the shift, someone at position 3 could end up first in line while still showing as 3.

- A completed hike means closed and past its start date. HikeStatus has no COMPLETED value. A hike that is closed and has already started is effectively over, since nobody can sign up or cancel any more. So this is a reasonable assumption that doesn’t need a new status value.

- Promotion on cancel. When a confirmed hiker cancels and the hike was full, a spot opens up. The first person on the waitlist becomes CONFIRMED and the remaining positions shift up. That person keeps their original sign-up time, because they did sign up at that time and it keeps the history accurate. They get an email so they know they now have a spot.

## 4. Domain Models (Class Diagrams)

### 4.1. HikerandOrganizerManagement

```mermaid
classDiagram
    class MembershipStatus {
        <<enumeration>>
        ACTIVE
        EXPIRED
        SUSPENDED
    }

    class SkillLevel {
        <<enumeration>>
        BEGINNER
        INTERMEDIATE
        ADVANCED
        EXPERT
    }

    class Hiker {
        <<entity>>
        +UUID id
        +String email
        +String passwordHash
        +MembershipStatus membershipStatus
        +SkillLevel organizerLevel [0..1]
        +updatePersonalInformation(hikerInfo)
        +updateMembershipStatus(status)
        +recordLeaderCertification(certification, level)
    }

    class Invitation {
        <<entity>>
        +String code
        +Boolean used
        +markUsed()
    }

    class PersonalInformation {
        <<valueObject>>
        +String names
        +String phone
        +String homeAddress
        +LocalDate dateOfBirth
        +String emergencyContactName
        +String emergencyContactPhone
        +SkillLevel skillLevel
    }

    class WaiverAcceptance {
        <<valueObject>>
        +Boolean waiverAccepted
        +ZonedDateTime acceptedAt
        +String guardianName
        +Boolean guardianWaiverAccepted
        +ZonedDateTime guardianAcceptedAt
    }

    class LeaderCertification {
        <<valueObject>>
        +String certificateNumber
        +LocalDate issueDate
        +LocalDate expiryDate
    }

    Hiker "1" *-- "1" PersonalInformation : personalInformation
    Hiker "1" *-- "1" WaiverAcceptance : waiver
    Hiker "1" *-- "0..1" LeaderCertification : certification
    Hiker --> MembershipStatus
    Hiker --> SkillLevel
```

### 4.2 Hike Management

```mermaid
classDiagram
    class Hike {
        <<entity aggregate root>>
        +UUID id
        +String title
        +String description
        +UUID trailId
        +UUID organizerId
        +ZonedDateTime startTime
        +ZonedDateTime registrationDeadline
        +Int expectedDurationMinutes
        +Int capacity
        +HikeStatus status
        +close()
        +cancel(reason)
    }
    class HikeLifecycleRecord {
        <<valueObject>>
        +HikeLifecycleAction action
        +String performer
        +String reason
        +ZonedDateTime occurredAt
    }
    class Trail {
        <<entity aggregate root>>
        +UUID id
    }
    class Hiker {
        <<entity aggregate root>>
        +UUID id
    }
    Hike "1" *-- "0..*" HikeLifecycleRecord
    Hike "0..*" --> "1" Trail : trailId
    Hike "0..*" --> "1" Hiker : organizerId
```

### 4.3 Sign-Up and Waitlist Management

```mermaid
classDiagram
    class SignUp {
        <<entity aggregate root>>
        +UUID id
        +UUID hikeId
        +UUID hikerId
        +SignUpStatus status
        +cancel()
    }
    class WaitlistPosition {
        <<valueObject>>
        +Int position
    }
    class Hike {
        <<entity aggregate root>>
        +UUID id
    }
    SignUp "1" *-- "0..1" WaitlistPosition
    SignUp "0..*" --> "1" Hike : hikeId
```

### 4.4 Hike Discovery and Matching

```mermaid
classDiagram
    class HikeDiscoveryFacade {
        -HikeListingRepository listings
        -EligibilityPolicy eligibilityPolicy
        -Clock clock
        +browse(criteria: HikeSearchCriteria, hikerSkill: SkillLevel) List~BrowsedHike~
    }

    class HikeListingRepository {
        <<interface>>
        +findAll() List~HikeListing~
    }

    class HikeListing {
        +UUID hikeId
        +String title
        +String description
        +String trailName
        +SkillLevel difficulty
        +LocalDateTime startTime
        +Int expectedDurationMinutes
        +LocalDateTime registrationDeadline
        +String startingPoint
        +String organizerName
        +Int capacity
        +Int confirmedParticipants
        +HikeListingStatus status
        +isBrowsable(now: LocalDateTime) Boolean
        +remainingSpots() Int
    }

    class HikeSearchCriteria {
        +String trailName
        +LocalDate startDate
        +SkillLevel difficulty
        +matches(listing: HikeListing) Boolean
    }

    class EligibilityPolicy {
        +isEligible(hikerSkill: SkillLevel, difficulty: SkillLevel) Boolean
    }

    class BrowsedHike {
        +HikeListing listing
        +Boolean eligible
    }

    class HikeListingStatus {
        <<enumeration>>
    }

    class SkillLevel {
        <<enumeration>>
    }

    HikeDiscoveryFacade --> HikeListingRepository : uses
    HikeDiscoveryFacade --> EligibilityPolicy : uses
    HikeDiscoveryFacade --> HikeSearchCriteria : receives
    HikeDiscoveryFacade --> BrowsedHike : returns
    HikeListingRepository --> HikeListing : retrieves
    HikeSearchCriteria --> HikeListing : matches
    EligibilityPolicy --> SkillLevel : evaluates
    HikeListing --> HikeListingStatus : has status
    HikeListing --> SkillLevel : has difficulty
    BrowsedHike --> HikeListing : contains
```

### 4.5 Trail Catalog

```mermaid
classDiagram
    class Trail {
        <<entity>>
        +UUID id
        +String name
        +Boolean hikingPermitted
        +SkillLevel difficulty
        +OpenSeason openSeason
        +startingPoint() : RoutePoint
        +allowsHike(LocalDate date) : Boolean
    }

    class Route {
        <<valueObject>>
        +List~RoutePoint~ points
    }

    class RoutePoint {
        <<valueObject>>
        +Double latitude
        +Double longitude
    }

    class OpenSeason {
        <<enumeration>>
        YEAR_ROUND
        SUMMER_ONLY
        WINTER_ONLY
        +isOpenOn(LocalDate date) : Boolean
    }

    Trail "1" *-- "1" Route
    Trail "1" *-- "1" OpenSeason
    Route "1" *-- "1..*" RoutePoint
    note for Trail "Aggregate root of the Trail aggregate. Difficulty uses the four-level SkillLevel scale (D1 assumption 7)."
```

### 4.6 Reporting

```mermaid
classDiagram
    class TrailUsageReportService {
        <<domainService>>
        +generate(UUID trailId, ReportingPeriod period) : TrailUsageReport
    }
    class TrailUsageDataSource {
        <<interface>>
        +hikesOnTrail(UUID trailId, ReportingPeriod period) : List~HikeUsage~
    }
    class TrailUsageReport {
        <<valueObject>>
        +UUID trailId
        +ReportingPeriod period
        +Int totalHikes
        +Int cancelledHikes
        +Int confirmedParticipants
    }
    class ReportingPeriod {
        <<valueObject>>
        +LocalDate startDate
        +LocalDate endDate
        +contains(LocalDate date) : Boolean
    }
    class HikeUsage {
        <<valueObject>>
        +UUID hikeId
        +Boolean cancelled
        +Int confirmedParticipants
    }
    TrailUsageReportService --> TrailUsageDataSource : reads
    TrailUsageReportService --> TrailUsageReport : creates
    TrailUsageDataSource --> HikeUsage : returns
    TrailUsageReport "1" *-- "1" ReportingPeriod
    note for TrailUsageReport "trailId is an id reference to Trail (Trail Catalog). No aggregate: the report is never stored."
    note for HikeUsage "hikeId is an id reference to Hike (Hike Management)."
```

### 4.7 Notifications and Reminders

```mermaid
classDiagram
    class HikeReminder {
        <<entity>>
        +UUID id
        +UUID hikeId
        +UUID hikerId
        +ZonedDateTime attemptedAt
        +ReminderDeliveryStatus status
    }
    class CancellationNotice {
        <<valueObject>>
        +UUID hikeId
        +String reason
    }

    class NotificationFacade {
        <<facade>>
        +sendReminder(hikeId)
        +sendCancellationNotice(hikeId, reason)
    }

    class HikeLookup {
        <<repository/service>>
        +findById(hikeId) Hike
        +confirmedHikers(hikeId) List~UUID~
    }

    class HikeNotificationService {
        <<domain service port>>
        +notifyCancellation(hike)
    }

    class EmailService {
        <<external service>>
        +sendReminder()
        +sendCancellationNotice()
    }

    NotificationFacade --> HikeLookup : retrieves hike and recipients
    NotificationFacade --> HikeNotificationService : coordinates notification
    HikeNotificationService --> EmailService : sends email
    NotificationFacade --> HikeReminder : records attempts
    NotificationFacade --> CancellationNotice : creates notice
```

### 4.8 Authentication and Authorization

```mermaid
classDiagram
    class AuthenticatedActor {
        <<data transfer object>>
        +String subject
    }

    class AuthenticatedHikerResolver {
        <<interface>>
        +resolve(actor: AuthenticatedActor) UUID?
        +resolveValidHikerId(actor: AuthenticatedActor) UUID?
    }

    class HikerRepository {
        <<interface>>
        +findById(id: UUID) Hiker?
        +findByEmail(email: String) Hiker?
        +existsByEmail(email: String) Boolean
        +save(hiker: Hiker)
    }

    class HikerFacade {
        -HikerRepository hikers
        -AuthenticatedHikerResolver hikerResolver
        +skillLevelOf(actor: AuthenticatedActor) SkillLevel?
        +hikerFor(actor: AuthenticatedActor) Hiker?
        +updatePersonalInformation(actor: AuthenticatedActor, information: UpdateHikerPersonalInformationDto) Boolean
    }

    class Hiker {
        +UUID id
        +String email
        +MembershipStatus membershipStatus
        +SkillLevel skillLevel
        +isActiveMember() Boolean
        +isOrganizer() Boolean
    }

    HikerFacade --> AuthenticatedHikerResolver : uses
    HikerFacade --> HikerRepository : uses
    HikerRepository --> Hiker : retrieves
    AuthenticatedHikerResolver ..> AuthenticatedActor : resolves identity
    HikerFacade ..> AuthenticatedActor : receives
```

### 4.9 Weather Forecasting

```mermaid
classDiagram
    class WeatherForecast {
        <<valueObject>>
        +LocalDate date
        +ForecastLocation location
        +PrecipitationType precipitation
        +warning() : WeatherWarning
    }
    class ForecastLocation {
        <<valueObject>>
        +Double latitude
        +Double longitude
    }
    class PrecipitationType {
        <<enumeration>>
        NONE
        RAIN
        SNOW
    }
    class WeatherWarning {
        <<valueObject>>
        +PrecipitationType type
        +String message
    }
    class WeatherForecastingFacade {
        <<facade>>
        +warningFor(ForecastLocation location, LocalDate date) : WeatherWarning
    }
    class WeatherService {
        <<interface>>
        +forecastFor(ForecastLocation location, LocalDate date) : WeatherForecast
    }
    WeatherForecast "1" *-- "1" ForecastLocation
    WeatherForecast "1" --> "1" PrecipitationType
    WeatherForecastingFacade --> WeatherService : uses
    WeatherForecastingFacade --> WeatherWarning : creates
    note for WeatherForecastingFacade "Returns null when the forecast is unavailable or shows no rain or snow. The failure is logged."
```

## 5. Use Case Realizations (Sequence Diagrams)

### 5.1 Register Hiker

#### Level 1
The visitor submits RegisterHikerDto to RegisterHikerApplication. The application delegates registration to HikerFacade. Successful registration returns the new hiker’s UUID. An invalid invitation, duplicate email or invalid registration information results in null, following the supplied contract scenarios.

```mermaid
sequenceDiagram
    actor Visitor
    participant App as RegisterHikerApplication
    participant Facade as HikerFacade
    Visitor->>App: registerHiker(hikerInfo)
    App->>Facade: registerHiker(hikerInfo)
    alt registration valid and saved
        Facade-->>App: hikerId
        App-->>Visitor: hikerId
    else invalid invitation, duplicate email, or invalid input
        Facade-->>App: null
        App-->>Visitor: null
    end
```

#### Level 2: validation
HikerFacade retrieves the invitation using InvitationRepository and checks email uniqueness using HikerRepository. RegistrationValidationService checks the invitation, required fields, age and waiver requirements. If validation fails, the command returns null without saving a hiker.

```mermaid
sequenceDiagram
    participant Facade as HikerFacade
    participant Invitations as InvitationRepository
    participant Hikers as HikerRepository
    participant Validation as RegistrationValidationService
    Facade->>Invitations: findByCode(invitationCode)
    Invitations-->>Facade: invitation or null
    Facade->>Hikers: existsByEmail(email)
    Hikers-->>Facade: emailExists
    Facade->>Validation: validate(hikerInfo, invitation, emailExists, today)
    Note right of Validation: Check unused invitation, unique email and mandatory fields.<br/>Check waiver and guardian consent when age is under 18.
    Validation-->>Facade: valid or invalid
    alt invalid
        Facade-->>Facade: Result is null
        Note over Facade: No hiker is saved, no invitation is consumed and no change event is emitted.
    else valid
        Facade-->>Facade: Continue phases B and C, then return hikerId
    end
```

#### Level 2: hiker creation
This phase runs only after validation succeeds. Registration then continues with invitation consumption in Phase C. Creating the hiker and consuming the invitation must succeed together; otherwise, neither change is kept. Success is returned and domain events are published only after both changes complete.

```mermaid
sequenceDiagram
    participant Facade as HikerFacade
    participant Factory as HikerFactory
    participant Repo as HikerRepository
    Facade->>Factory: create(hikerInfo, clock.now())
    Note over Factory: Obtain a fresh UUID and hash the password using an injected password-hashing service.
    Factory-->>Facade: hiker
    Note over Factory: Personal info comes from DTO fields. Waiver records acceptance time and guardian details when applicable.
    Facade->>Repo: save(hiker)
    Repo-->>Facade: saved
```

#### Level 2: invitation consumption and domain events
HikerRegistered covers creation, initial ACTIVE membership and recorded waiver acceptance. InvitationUsed identifies the consumed code and the registered hiker. 

```mermaid
sequenceDiagram
    participant Facade as HikerFacade
    participant Invitation as Invitation
    participant Repo as InvitationRepository
    participant Events as DomainEventEmitter
    Facade->>Invitation: markUsed()
    Note right of Invitation: Set used to true
    Facade->>Repo: save(invitation)
    Note over Facade: Complete atomic save of hiker and invitation. Roll back both on failure.
    Facade->>Events: emit(HikerRegistered)
    Note right of Events: Records hiker creation, ACTIVE membership and waiver acceptance.
    Facade->>Events: emit(InvitationUsed)
    Note right of Events: Payload identifies invitation code and new hiker ID.
    Note over Facade: Publish only after both saves succeed.
    Facade-->>Facade: return hiker.id
    Note over Facade: Return hiker.id to RegisterHikerApplication
```

### 5.2 Update Hiker Personal Information

#### Level 1
The application receives the trusted authenticated actor and the update DTO. HikerFacade coordinates changes to that actor’s own profile. A successful update returns true. An invalid session or an actor without a hiker account returns false.

```mermaid
sequenceDiagram
    actor Hiker
    participant App as UpdateHikerApplication
    participant Facade as HikerFacade
    Hiker->>App: updatePersonalInformation(actor, hikerInfo)
    App->>Facade: updatePersonalInformation(actor, hikerInfo)
    alt valid authenticated hiker and existing profile
        Facade-->>App: true
        App-->>Hiker: true
    else invalid session or hiker not found
        Facade-->>App: false
        App-->>Hiker: false
    end
```

#### Level 2
AuthenticatedHikerResolver resolves the hiker identifier from the trusted actor and checks session validity. HikerFacade retrieves the Hiker through HikerRepository and delegates the profile change to the Hiker.
The editable fields are names, phone, home address, emergency contact information and skill level. Email, date of birth, membership, certification, organizer level, password and recorded waiver acceptance remain unchanged. Existing sign-ups are also unchanged.
After saving the updated hiker, the facade emits HikerPersonalInformationUpdated and returns true. 

```mermaid
sequenceDiagram
    participant Facade as HikerFacade
    participant Resolver as AuthenticatedHikerResolver
    participant Repo as HikerRepository
    participant Hiker as Hiker
    participant Events as DomainEventEmitter
    Facade->>Resolver: resolveValidHikerId(actor)
    Resolver-->>Facade: hikerId or null
    alt valid authenticated hiker
        Facade->>Repo: findById(hikerId)
        Repo-->>Facade: hiker or null
        alt hiker exists
            Facade->>Hiker: updatePersonalInformation(hikerInfo)
            Note right of Hiker: Replace names, phone, address, emergency contact and skill level.<br/>Preserve email, birth date, membership, certification, organizer level, password and waiver.<br/>EXPIRED or SUSPENDED membership does not block this operation.
            Facade->>Repo: save(hiker)
            Facade->>Events: emit(HikerPersonalInformationUpdated)
            Note right of Events: Identifies hiker and changed profile fields.
            Facade-->>Facade: return true
        else hiker not found
            Facade-->>Facade: return false
        end
    else invalid session
        Facade-->>Facade: return false
    end
```

### 5.3 Update Hiker Membership Status
#### Level 1

```mermaid
sequenceDiagram
    actor Administrator
    participant App as UpdateHikerApplication
    participant Facade as HikerFacade
    Administrator->>App: updateMembershipStatus(actor, dto)
    App->>Facade: updateMembershipStatus(actor, hikerId, status)
    Facade-->>App: Boolean
    App-->>Administrator: Boolean
```

#### Level 2

```mermaid
sequenceDiagram
    participant App as UpdateHikerApplication
    participant Facade as HikerFacade
    participant Auth as AdministratorAuthority
    participant Repo as HikerRepository
    participant Hiker as Hiker
    participant Events as DomainEventEmitter
    App->>Facade: updateMembershipStatus(actor, hikerId, newStatus)
    Facade->>Auth: isAdministrator(actor)
    Auth-->>Facade: Boolean
    alt not administrator or invalid session
        Facade-->>App: false
    else administrator
        Facade->>Repo: findById(hikerId)
        Repo-->>Facade: hiker or null
        alt hiker found
            Facade->>Hiker: changeMembershipStatus(newStatus)
            Hiker-->>Facade: previousStatus
            Facade->>Repo: save(hiker)
            Facade->>Events: emit(HikerMembershipStatusUpdated)
            Note over Hiker: Existing sign-ups are another aggregate and are not touched.
            Facade-->>App: true
        else target not found
            Facade-->>App: false
        end
    end
```

### 5.4 Record Leader Certification  

#### Level 1

```mermaid
sequenceDiagram
    actor Administrator
    participant App as UpdateHikerApplication
    participant Certification as LeaderCertification
    participant Facade as HikerFacade
    Administrator->>App: updateHikerCertification(actor, dto)
    App->>Certification: create(certificateNumber, issueDate, expiryDate)
    Certification-->>App: LeaderCertification
    App->>Facade: recordLeaderCertification(actor, hikerId, certification, level)
    Facade-->>App: Boolean
    App-->>Administrator: Boolean
```

#### Level 2

```mermaid
sequenceDiagram
    participant App as UpdateHikerApplication
    participant Facade as HikerFacade
    participant Auth as AdministratorAuthority
    participant Certification as LeaderCertification
    participant Repo as HikerRepository
    participant Hiker as Hiker
    participant Events as DomainEventEmitter
    App->>Facade: recordLeaderCertification(actor, hikerId, certification, level)
    Facade->>Auth: isAdministrator(actor)
    Auth-->>Facade: Boolean
    Facade->>Certification: isWellFormed()
    Certification-->>Facade: Boolean
    alt authorized and certification is valid
        Facade->>Repo: findById(hikerId)
        Repo-->>Facade: hiker or null
        alt hiker found
            Facade->>Hiker: recordCertification(certification, level)
            Facade->>Repo: save(hiker)
            Facade->>Events: emit(HikerCertificationRecorded)
            Facade-->>App: true
        else target not found
            Facade-->>App: false
        end
    else unauthorized or malformed certification
        Facade-->>App: false
    end
```

### 5.5 Browse Hikes

#### Level 1

```mermaid
sequenceDiagram
    actor User as Visitor or Hiker
    participant App as BrowseHikesApplication
    participant Hiker as HikerFacade
    participant Discovery as HikeDiscoveryFacade
    User->>App: browseHikes(BrowseHikesDto)
    opt DTO has authenticated actor
        App->>Hiker: skillLevelOf(actor)
        Hiker-->>App: SkillLevel or null
    end
    App->>Discovery: browse(criteria, skillLevel)
    Discovery-->>App: List of BrowsedHike
    App-->>User: List of BrowseHikeResultDto
```

#### Level 2

```mermaid
sequenceDiagram
    participant App as BrowseHikesApplication
    participant Discovery as HikeDiscoveryFacade
    participant Repo as HikeListingRepository
    participant Listing as HikeListing
    participant Criteria as HikeSearchCriteria
    participant Policy as EligibilityPolicy
    App->>Discovery: browse(criteria, hikerSkill)
    Discovery->>Repo: findAll()
    Repo-->>Discovery: List of HikeListing
    loop each listing
        Discovery->>Listing: isBrowsable(now)
        Listing-->>Discovery: Boolean
        Discovery->>Criteria: matches(listing)
        Criteria-->>Discovery: Boolean
    end
    Note over Discovery: Keep matching browsable listings and sort by startTime
    loop each kept listing
        Discovery->>Policy: isEligible(hikerSkill, difficulty)
        Policy-->>Discovery: Boolean
    end
    Note over Discovery: Keep matching browsable listings, sort by startTime.
    Discovery-->>App: List of BrowsedHike
    Note over App: Each BrowsedHike is mapped to a BrowseHikeResultDto with remainingSpots.
```

### 5.6 Sign Up for Hike

#### Level 1

```mermaid
sequenceDiagram
    actor Hiker
    participant CARHMS as CAR-HMS
    Hiker->>CARHMS: Request to sign up for a hike
    CARHMS-->>Hiker: Display sign-up result
    alt Sign-up successful
        CARHMS-->>Hiker: Display confirmation
    else Sign-up unsuccessful
        CARHMS-->>Hiker: Display reason for rejection
    end
```

#### Level 2

```mermaid
sequenceDiagram
    participant App as SignUpForHikeApplication
    participant Hike as HikeManagement
    participant SignUp as SignUpandWaitlistManagement
    participant Hiker as HikerandOrganizerManagement
    App->>Hiker: Check membership and skill eligibility
    Hiker-->>App: Return eligibility result
    alt Eligibility fails
        App-->>App: Return unsuccessful result
    else Eligibility succeeds
        App->>Hike: Retrieve hike details
        Hike-->>App: Return hike details
        App->>SignUp: Check deadline and duplicate registration
        SignUp-->>App: Return validation result
        alt Validation fails
            App-->>App: Return unsuccessful result
        else Validation succeeds
            App->>SignUp: Check hike capacity
            SignUp-->>App: Return capacity status
            alt Available place
                App->>SignUp: Create confirmed sign-up
                SignUp-->>App: Return sign-up ID
            else Hike is full
                App->>SignUp: Add hiker to waitlist
                SignUp-->>App: Return waitlist ID
            end
        end
    end
```

### 5.7 Cancel Sign-Up

#### Level 1

```mermaid
sequenceDiagram
    actor Hiker
    participant CARHMS as CAR-HMS
    Hiker->>CARHMS: Request to cancel sign-up
    CARHMS-->>Hiker: Display cancellation result
    alt Cancellation successful
        CARHMS-->>Hiker: Display cancellation confirmation
    else Cancellation unsuccessful
        CARHMS-->>Hiker: Display reason for rejection
    end
```

#### Level 2

```mermaid
sequenceDiagram
    participant App as CancelSignUpApplication
    participant SignUp as SignUpandWaitlistManagement
    participant Hike as HikeManagement
    Note over App: signUpId: UUID<br/>AuthenticatedActor
    App->>SignUp: Validate cancellation request
    SignUp-->>App: Return validation result
    alt Validation fails
        App-->>App: Return false
    else Validation succeeds
        App->>SignUp: Cancel sign-up
        SignUp-->>App: Return cancellation result
        alt Confirmed sign-up cancelled
            App->>SignUp: Check waitlist
            SignUp-->>App: Return waitlist status
            alt Waitlisted participant exists
                App->>SignUp: Promote first waitlisted hiker
                SignUp-->>App: Return promotion result
            else No waitlisted participant
                App->>Hike: Update hike status if appropriate
                Hike-->>App: Return updated status
            end
        else Waitlisted sign-up cancelled
            App-->>App: Complete cancellation
        end
    end
    App-->>App: Return true or false
```

### 5.8 Create Hike

#### Level 1

```mermaid
sequenceDiagram
    actor Organizer
    participant App as CreateHikeApplication
    participant Facade as HikeFacade
    participant Repo as HikeRepository
    Organizer->>App: createHike(actor, dto)
    App->>Facade: create(actor, dto)
    Facade->>Facade: validate organizer, trail, dates and capacity
    Facade->>Repo: save(hike)
    Facade-->>App: hikeId
    App-->>Organizer: hikeId
```

#### Level 2

```mermaid
sequenceDiagram
    participant App as CreateHikeApplication
    participant Facade as HikeFacade
    participant Organizer as OrganizerResolver
    participant Hiker as HikerLookup
    participant Trail as TrailHikePolicy
    participant Factory as HikeFactory
    participant Repo as HikeRepository
    participant Events as DomainEventEmitter
    App->>Facade: create(actor, dto)
    Facade->>Organizer: resolve(actor)
    Organizer-->>Facade: organizerId
    Facade->>Hiker: findById(organizerId)
    Hiker-->>Facade: certified organizer
    Facade->>Trail: allowsHike(trailId, startDate)
    Trail-->>Facade: allowed
    Facade->>Factory: create(dto, organizerId, timestamps)
    Factory-->>Facade: Hike
    Facade->>Repo: save(hike)
    Facade->>Events: emit(HikeCreated)
```

### 5.9 Close Hike

#### Level 1

```mermaid
sequenceDiagram
    participant Scheduler
    participant App as CloseHikeApplication
    participant Facade as HikeFacade
    Scheduler->>App: closeHike(dto)
    App->>Facade: close(hikeId)
    Facade-->>App: true or false
```

#### Level 2

```mermaid
sequenceDiagram
    participant Scheduler
    participant App as CloseHikeApplication
    participant Facade as HikeFacade
    participant Repo as HikeRepository
    participant Hike as Hike
    participant Events as DomainEventEmitter
    Scheduler->>App: closeHike(dto)
    App->>Facade: close(hikeId)
    Facade->>Repo: findById(hikeId)
    Repo-->>Facade: Hike
    Facade->>Hike: close(now, "System")
    Hike-->>Facade: true or false
    Facade->>Repo: save(hike)
    Facade->>Events: emit(HikeClosed)
    Facade-->>App: true
```

### 5.10 Cancel Hike

#### Level 1

```mermaid
sequenceDiagram
    actor Organizer
    participant App as CancelHikeApplication
    participant Facade as HikeFacade
    Organizer->>App: cancelHike(actor, dto)
    App->>Facade: cancel(actor, hikeId, reason)
    Facade-->>App: true or false
```

#### Level 2

```mermaid
sequenceDiagram
    actor Organizer
    participant App as CancelHikeApplication
    participant Facade as HikeFacade
    participant Repo as HikeRepository
    participant Hike as Hike
    participant Notifications as HikeNotificationService
    participant Events as DomainEventEmitter
    Organizer->>App: cancelHike(actor, dto)
    App->>Facade: cancel(actor, hikeId, reason)
    Facade->>Repo: findById(hikeId)
    Repo-->>Facade: Hike
    Facade->>Facade: authorize actor
    Facade->>Hike: cancel(now, actor.subject, reason)
    Hike-->>Facade: true or false
    Facade->>Repo: save(hike)
    Facade->>Notifications: notifyCancellation(hike)
    Facade->>Events: emit(HikeCancelled)
    Facade-->>App: true
```

### 5.11 Send Hike Reminder

#### Level 1

```mermaid
sequenceDiagram
    participant Scheduler
    participant App as SendHikeReminderApplication
    participant Facade as NotificationFacade
    participant Email as EmailService
    Scheduler->>App: sendHikeReminder(hikeInfo)
    App->>Facade: prepareHikeReminder(hikeInfo.hikeId)
    Facade-->>App: reminderInfo (or null)
    alt reminderInfo is null
        App-->>Scheduler: false
    else
        loop for each recipient
            App->>Email: sendReminder(recipient.email, reminderInfo)
            Email-->>App: status
            App->>Facade: recordReminder(hikeId, recipient.hikerId, status)
        end
        App-->>Scheduler: true
    end
```

#### Level 2

```mermaid
sequenceDiagram
    participant App as SendHikeReminderApplication
    participant Facade as NotificationFacade
    participant Clock
    participant Hike as HikeLookup
    participant Reminders as HikeReminderRepository
    participant Trail as TrailLookup
    participant Weather as WeatherForecastingFacade
    participant Hiker as HikerLookup
    participant Factory as HikeReminderFactory
    participant Events as DomainEventEmitter

    Note over App,Events: prepareHikeReminder
    App->>Facade: prepareHikeReminder(hikeId)
    Facade->>Clock: now()
    Clock-->>Facade: now
    Facade->>Hike: findById(hikeId)
    Hike-->>Facade: hike
    Facade->>Reminders: existsForHike(hikeId)
    Reminders-->>Facade: alreadySent
    Facade->>Facade: canSendReminder(hike, now, alreadySent)
    alt cannot send
        Facade-->>App: null
    else can send
        Facade->>Trail: findById(hike.trailId)
        Trail-->>Facade: trail
        Facade->>Weather: warningFor(ForecastLocation(trail.startingPoint()), hike.startTime.toLocalDate())
        Weather-->>Facade: warning (or null)
        Facade->>Hike: confirmedHikers(hikeId)
        Hike-->>Facade: hikerIds
        loop for each hikerId
            Facade->>Hiker: findById(hikerId)
            Hiker-->>Facade: hiker
        end
        Facade-->>App: reminderInfo(hike, trail, warning, recipients)
    end

    Note over App,Events: recordReminder (once per recipient)
    App->>Facade: recordReminder(hikeId, hikerId, status)
    Facade->>Clock: now()
    Clock-->>Facade: now
    Facade->>Factory: create(hikeId, hikerId, now, status)
    Factory-->>Facade: reminder
    Facade->>Reminders: save(reminder)
    Facade->>Events: emit(HikeReminderSent(reminder, "System"))
```

## 6. AI Assistance Declaration

Lina : I used OpenAI Codex (GPT-6.1 Sol) to help write the Kotlin code for Register Hiker and Update Personal Information. I asked it to follow our existing contracts, reuse the shared Hiker model and update the Cucumber steps and test stubs. I also asked it to add checks that the results match the contracts, such as creating a hiker after valid registration and keeping protected information unchanged during a profile update. I verified the code by running hikerContracts in my terminal: all 23 scenarios passed

Ipinoluwa Hezekiah Shobayo: I used the Copilot GPT 5.6 to help generate and organize the Kotlin implementation for the Hike Management domain. I asked it to follow the existing project structure and contracts, and to implement the Hike aggregate, lifecycle records, repositories, factory, facade, domain events, and application services for Create Hike, Close Hike, and Cancel Hike. I reviewed the generated code, corrected compilation issues, and verified the implementation with `./gradlew compileKotlin test --tests 'seg3102.hikingapp.domain.HikeManagement.HikeTest'`, which completed successfully. The full Cucumber suite still requires the remaining step definitions for the Create Hike, Close Hike, and Cancel Hike contracts.

Joshua Fong Suk Koon: I used Claude Code (Claude Opus 5.5, Anthropic) to write the code for Send Hike Reminder from my sequence diagrams: the Notifications domain classes, EmailService, SendHikeReminderApplication, the stubs and the Cucumber steps. It also moved the clock and true/false steps into shared steps and wrote one Section 3 bullet on reminder behaviour. After merging Alae's branch, I used it to finish the Sign Up for Hike and Cancel Sign-Up code (steps, stubs, SignUpEmailService and facade fixes) and to fix shared-step conflicts that broke one Cancel Hike scenario. I made all my diagrams myself; Claude only pointed out inconsistencies as questions for the code, and I made every change. All 144 tests pass locally and in the linked CI run.

Alae Kabir: I used OpenAI ChatGPT (GPT-6) to help implement the Sign-Up and Waitlist Management functionality in Kotlin. I asked it to follow the existing project structure and contracts, and help implement the SignUp domain classes, repository, SignUpLookup interface, SignUpFacade, CancelSignUpFacade, and application classes. I also used it to implement membership and eligibility checks, confirmed registrations, waitlist management, cancellations, and automatic promotion of waitlisted hikers. I reviewed the generated code, resolved compilation issues, and verified the implementation using `.\gradlew.bat compileKotlin`, which completed successfully.

Sonja Jovic: I used Claude (Claude Sonnet 4.6, Anthropic) only to help write the Kotlin code for Update Hiker Membership Status, Record Leader Certification and Browse Hikes. I asked it to follow the existing project structure and contracts, and to implement the domain classes for Hike Discovery and Matching, Trail Catalog, Reporting and Weather Forecasting, the administration additions to the Hiker module, the application classes, the test stubs and the Cucumber step definitions for the administration and browsing features. I created the class diagrams for 4.5, 4.6 and 4.9 and the Level 1 and Level 2 sequence diagrams for 5.3, 5.4 and 5.5 myself, without AI. I reviewed the generated code against my diagrams and the contracts, and verified it by running `./gradlew test`.

## Bonus: Continuous Integration

The `Contracts` workflow in `.github/workflows/contracts.yml` is triggered manually (`workflow_dispatch`) and has a 15-minute timeout. It runs on `ubuntu-latest` with JDK 21, runs all Cucumber contracts with `./gradlew test`, and uploads the test reports as an artifact.

- First run (failing, before all use cases were implemented): <https://github.com/SEG3102-Fall2026/seg3102-f26-group-08/actions/runs/41703461923>
- Latest run (all contracts passing, 144 tests on `main`): <https://github.com/SEG3102-Fall2026/seg3102-f26-group-08/actions/runs/42559003571>

## 7. References

1. CAR-HMS Initial Requirements Document (CAR-Req-01), SEG3102, University of Ottawa, Fall 2026.
2. Deliverable 2: Domain, project specification, SEG3102, University of Ottawa, Fall 2026.
3. Deliverable 1 reference solution elements, provided by the course instructor, SEG3102, University of Ottawa, Fall 2026.
4. Team 8 Deliverable 1 report: [deliverable-1.md](deliverable-1.md)
5. Course example of use case realizations (`uc_realization` branch): <https://github.com/SEG3102-Fall2026/auction-system-tutorials>
6. Team GitHub repository: <https://github.com/SEG3102-Fall2026/seg3102-f26-group-08>
7. National Capital Commission trail dataset: <https://ncc-hub-ncc-ccn.hub.arcgis.com/datasets/c0b7abc0c9a74a0285807ea257ae4e00_1/about>
8. Cucumber documentation: <https://cucumber.io/docs/>
9. Kotlin documentation: <https://kotlinlang.org/docs/>
10. Mermaid documentation (class and sequence diagrams): <https://mermaid.js.org/>
11. GitHub Actions documentation (manually triggered workflows): <https://docs.github.com/en/actions>
12. Guidelines for declaring the use of LLMs in software engineering: <https://llm-guidelines.org/guidelines/declare-usage/>
13. Generative AI tools named in Section 6: Claude Code <https://claude.com/claude-code>, Claude <https://claude.ai>, OpenAI Codex <https://openai.com/codex/>, OpenAI ChatGPT <https://chatgpt.com/>, GitHub Copilot <https://github.com/features/copilot>
