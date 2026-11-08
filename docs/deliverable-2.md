University of Ottawa
SEG 3102 - Software Design and Architecture - Fall 2026

# The Cairn Hiking Event Management System (CAR-HMS)
Deliverable 2 

## Team 8
Joshua Fong Suk Koon - 300326710
Alae Kabir - 300357880
Sonja Jovic- 300360198 (sonja-jovic)
Ipinoluwa Hezekiah Shobayo - 300381875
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
| Joshua Fong Suk Koon       | **Section 5 + Code:** Send Hike Reminder<br><br>**Section 6 + 7:** AI Declaration + References<br>**Bonus:** Continuous Integration<br>Ensure all contracts pass together using ./gradlew test |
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

## 4. Domain Models (Class Diagrams)

### 4.1. HikerandOrganizerManagement

![4.1. HikerandOrganizerManagement](diagrams/hiker-domain.png)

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

![4.5 Trail Catalog](diagrams/4.5-trail-catalog-class-diagram.png)

### 4.6 Reporting

![4.6 Reporting](diagrams/4.6-reporting-class-diagram.png)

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
    class EmailService {
        <<service>>
        +sendReminder()
        +sendCancellationNotice()
    }
    HikeReminder "0..*" --> "1" EmailService
    CancellationNotice "1" --> "1" EmailService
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

![4.9 Weather Forecasting](diagrams/4.9-weather-forecasting-class-diagram.png)

## 5. Use Case Realizations (Sequence Diagrams)

### 5.1 Register Hiker

#### Level 1
The visitor submits RegisterHikerDto to RegisterHikerApplication. The application delegates registration to HikerFacade. Successful registration returns the new hiker’s UUID. An invalid invitation, duplicate email or invalid registration information results in null, following the supplied contract scenarios.

![5.1 Register Hiker ? Level 1](diagrams/register-hiker-level1.png)

#### Level 2: validation
HikerFacade retrieves the invitation using InvitationRepository and checks email uniqueness using HikerRepository. RegistrationValidationService checks the invitation, required fields, age and waiver requirements. If validation fails, the command returns null without saving a hiker.

![5.1 Register Hiker ? Level 2: validation](diagrams/register-hiker-level2-validation.png)

#### Level 2: hiker creation
This phase runs only after validation succeeds. Registration then continues with invitation consumption in Phase C. Creating the hiker and consuming the invitation must succeed together; otherwise, neither change is kept. Success is returned and domain events are published only after both changes complete.

![5.1 Register Hiker ? Level 2: hiker creation](diagrams/register-hiker-level2-creation.png)

#### Level 2: invitation consumption and domain events
HikerRegistered covers creation, initial ACTIVE membership and recorded waiver acceptance. InvitationUsed identifies the consumed code and the registered hiker. 

![5.1 Register Hiker ? Level 2: invitation consumption and domain events](diagrams/register-hiker-level2-events.png)

### 5.2 Update Hiker Personal Information

#### Level 1
The application receives the trusted authenticated actor and the update DTO. HikerFacade coordinates changes to that actor’s own profile. A successful update returns true. An invalid session or an actor without a hiker account returns false.

![5.2 Update Hiker Personal Information ? Level 1](diagrams/update-personal-information-level1.png)

#### Level 2
AuthenticatedHikerResolver resolves the hiker identifier from the trusted actor and checks session validity. HikerFacade retrieves the Hiker through HikerRepository and delegates the profile change to the Hiker.
The editable fields are names, phone, home address, emergency contact information and skill level. Email, date of birth, membership, certification, organizer level, password and recorded waiver acceptance remain unchanged. Existing sign-ups are also unchanged.
After saving the updated hiker, the facade emits HikerPersonalInformationUpdated and returns true. 

![5.2 Update Hiker Personal Information ? Level 2](diagrams/update-personal-information-level2.png)

### 5.3 Update Hiker Membership Status
#### Level 1

![5.3 Update Hiker Membership Status ? Level 1](diagrams/5.3-level1.png)

#### Level 2

![5.3 Update Hiker Membership Status ? Level 2](diagrams/5.3-level2.png)

### 5.4 Record Leader Certification  

#### Level 1

![5.4 Record Leader Certification ? Level 1](diagrams/5.4-level1.png)

#### Level 2

![5.4 Record Leader Certification ? Level 2](diagrams/5.4-level2.png)

### 5.5 Browse Hikes

#### Level 1

![5.5 Browse Hikes ? Level 1](diagrams/5.5-level1.png)

#### Level 2

![5.5 Browse Hikes ? Level 2](diagrams/5.5-level2-eligibility.png)

![5.5 Browse Hikes ? Level 2](diagrams/5.5-level2-resolving-skill.png)

### 5.6 Sign Up for Hike

#### Level 1

![5.6 Sign Up for Hike ? Level 1](diagrams/5.6-level1.png)

#### Level 2

![5.6 Sign Up for Hike ? Level 2](diagrams/5.6-level2.png)

### 5.7 Cancel Sign-Up

#### Level 1

![5.7 Cancel Sign Up ? Level 1](diagrams/5.7-level1.png)

#### Level 2

![5.7 Cancel Sign Up ? Level 2](diagrams/5.7-level2.png)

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

```mermaid
sequenceDiagram
    participant Scheduler
    participant App as CloseHikeApplication
    participant Facade as HikeFacade
    participant Repo as HikeRepository
    participant Events as DomainEventEmitter
    Scheduler->>App: closeHike(dto)
    App->>Facade: close(hikeId)
    Facade->>Repo: findById(hikeId)
    Repo-->>Facade: Hike
    Facade->>Facade: close(now, "System")
    Facade->>Repo: save(hike)
    Facade->>Events: emit(HikeClosed)
    Facade-->>App: true
```

### 5.10 Cancel Hike

```mermaid
sequenceDiagram
    actor Organizer
    participant App as CancelHikeApplication
    participant Facade as HikeFacade
    participant Repo as HikeRepository
    participant Notifications as HikeNotificationService
    participant Events as DomainEventEmitter
    Organizer->>App: cancelHike(actor, dto)
    App->>Facade: cancel(actor, hikeId, reason)
    Facade->>Repo: findById(hikeId)
    Repo-->>Facade: Hike
    Facade->>Facade: authorize and cancel(reason)
    Facade->>Repo: save(hike)
    Facade->>Notifications: notifyCancellation(hike)
    Facade->>Events: emit(HikeCancelled)
    Facade-->>App: true
```

### 5.11 Send Hike Reminder

## 6. AI Assistance Declaration

Lina : I used OpenAI Codex to help write the Kotlin code for Register Hiker and Update Personal Information. I asked it to follow our existing contracts, reuse the shared Hiker model and update the Cucumber steps and test stubs. I also asked it to add checks that the results match the contracts, such as creating a hiker after valid registration and keeping protected information unchanged during a profile update. I verified the code by running hikerContracts in my terminal: all 23 scenarios passed

Ipinoluwa Hezekiah Shobayo: I used the Copilot GPT 5.6 to help generate and organize the Kotlin implementation for the Hike Management domain. I asked it to follow the existing project structure and contracts, and to implement the Hike aggregate, lifecycle records, repositories, factory, facade, domain events, and application services for Create Hike, Close Hike, and Cancel Hike. I reviewed the generated code, corrected compilation issues, and verified the implementation with `./gradlew compileKotlin test --tests 'seg3102.hikingapp.domain.HikeManagement.HikeTest'`, which completed successfully. The full Cucumber suite still requires the remaining step definitions for the Create Hike, Close Hike, and Cancel Hike contracts.

## 7. References
