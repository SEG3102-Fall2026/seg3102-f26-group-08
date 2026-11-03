University of Ottawa
SEG 3102 - Software Design and Architecture - Fall 2026

# The Cairn Hiking Event Management System (CAR-HMS)
Deliverable 2 

## Team 8
Joshua Fong Suk Koon - 300326710
Alae Kabir - 300357880
Sonja Jovic- 300360198 (sonja-jovic)
Ipinolywa Hezekiah Shobayo - 300381875
Lina EL Yacoubi - 300350357 (LinaElYacoubi)

Submitted to: Boqi Chen
Date: November 8, 2026


## 1. Executive Summary

This document presents the domain design and implementation approach for the Cairn Hiking Event Management System (CAR-HMS). It is intended for the course instructor, teaching assistants and project team. It covers the domain models, tactical design decisions and Level 1 and Level 2 use case realizations for hiker management, hike browsing and lifecycle, registrations, waitlists and reminders, together with the Kotlin implementation and executable Cucumber contracts described by Deliverable 2.

## 2. Team and Roles

| **Member** | **Tasks** |
|---|---|
| Lina El Yacoubi | **Section 5 + Code:** Register Hiker; Update Personal Information<br><br>**Section 1:** Executive Summary<br>**Section 2:** Team Roles<br><br>**Section 4:** HikerandOrganizerManagement |
| Sonja Jovic | **Section 5 + Code:** Update Membership Status; Record Leader Certification; Browse Hikes<br><br>**Section 4:** TrailCatalog, Reporting, WeatherForecasting |
| Person 3 (name to confirm) | **Section 5 + Code:** Create Hike; Close Hike; Cancel Hike<br><br>**Section 4:** SignUpandWaitlistManagement, NotificationsandReminders, HikeManagement |
| Person 4 (name to confirm) | **Section 5 + Code:** Sign Up for Hike; Cancel Sign-Up<br><br>**Section 4:** HikeDiscoveryandMatching, AuthenticationandAuthorization |
| Joshua Fong Suk Koon | **Section 5 + Code:** Send Hike Reminder<br><br>**Section 6 + 7:** AI Declaration + References<br>**Bonus:** Continuous Integration<br>Ensure all contracts pass together using ./gradlew test |
| Everyone | **Section 3:** Assumptions |

## 3. Assumptions and Design Choices

- We assume that HikerFacade coordinates registration and personal information update and that invitation records are managed within the same module. In this proposed design, Hiker stores the email and password hash. This ownership must be confirmed with the team if accounts or invitations are assigned to another module.

- Hiker and Invitation are separate aggregate roots. Hiker contains PersonalInformation and WaiverAcceptance value objects. Invitation is identified by its code.

- Password hashing uses an injected service. Registration time comes from an injectable application clock. A person aged exactly 18 is an adult. A minor must provide a guardian name and guardian waiver acceptance in addition to their own waiver acceptance following the supplied registration scenarios.

- We assume that creating the hiker and consuming the invitation form one atomic operation. If either change fails, neither is kept. Domain events are published after successful completion. The implementation must also prevent concurrent reuse of an invitation and duplicate email registration; two save calls alone do not guarantee these properties.

- Personal information updates identify the target from the trusted authenticated actor. Expired or suspended membership does not prevent the update. The notes in the diagrams describe processing and state changes; they are not additional method calls. Method and event names were chosen for this design.

- Trail difficulty and hiker skill use the same four-level scale: BEGINNER, INTERMEDIATE, ADVANCED and EXPERT. Trail seasons are defined as summer (May 1–October 31), winter (November 1–April 30), or year-round.

- Trail usage reports are generated from existing hike and sign-up data. Cancelled hikes count toward total hikes but do not contribute confirmed participants. Reporting periods include both their start and end dates.

- Weather forecasts use the trail's starting point. Rain and snow generate warnings, while unavailable forecasts or no precipitation result in no warning. Weather forecasting does not prevent a hike reminder from being sent.

- Browse Hikes displays upcoming OPEN and FULL hikes matching the search criteria, sorted by start time. Hikes up to one difficulty level above a hiker's skill are considered eligible. Visitors are not eligible, but all matching hikes remain visible regardless of eligibility.

## 4. Domain Models (Class Diagrams)

### 4.1. HikerandOrganizerManagement
Hiker is an entity identified by a UUID and is an aggregate root. PersonalInformation holds the profile fields. WaiverAcceptance records consent and its time, including guardian information when required. These value objects belong to the Hiker aggregate. Invitation is a separate aggregate root identified by its code and records whether it has been used.
Guardian fields and guardian acceptance time are optional for adults. The Kotlin model must represent that optionality. Updating PersonalInformation preserves the date of birth. Email, password, membership and recorded waiver acceptance remain unchanged.
[See diagram](diagrams/hiker-domain.png)

### 4.2 Hike Management

### 4.3 Sign-Up and Waitlist Management

### 4.4 Hike Discovery and Matching

### 4.5 Trail Catalog

[See diagram](diagrams/4.5-trail-catalog-class-diagram.png)

### 4.6 Reporting

[See diagram](diagrams/4.6-reporting-class-diagram.png)

### 4.7 Notifications and Reminders

### 4.8 Authentication and Authorization

### 4.9 Weather Forecasting

[See diagram](diagrams/4.9-weather-forecasting-class-diagram.png)

## 5. Use Case Realizations (Sequence Diagrams)

### 5.1 Register Hiker

#### Level 1
The visitor submits RegisterHikerDto to RegisterHikerApplication. The application delegates registration to HikerFacade. Successful registration returns the new hiker’s UUID. An invalid invitation, duplicate email or invalid registration information results in null, following the supplied contract scenarios.
[See diagram](diagrams/register-hiker-level1.png)

#### Level 2: validation
HikerFacade retrieves the invitation using InvitationRepository and checks email uniqueness using HikerRepository. RegistrationValidationService checks the invitation, required fields, age and waiver requirements. If validation fails, the command returns null without saving a hiker, consuming the invitation or emitting a change event.
[See diagram](diagrams/register-hiker-level2-validation.png)

#### Level 2: hiker creation
After validation succeeds, HikerFactory creates a Hiker with a new UUID, a password hash, the supplied personal information, recorded waiver acceptance and ACTIVE membership. HikerRepository saves the new aggregate. The operation continues with invitation consumption before reporting success.
This phase runs only after validation succeeds. Registration then continues with invitation consumption in Phase C. Creating the hiker and consuming the invitation must succeed together; otherwise, neither change is kept. Success is returned and domain events are published only after both changes complete.
[See diagram](diagrams/register-hiker-level2-creation.png)

#### Level 2: invitation consumption and domain events
HikerFacade asks the Invitation to mark itself used and saves it through InvitationRepository. Hiker creation and invitation consumption must complete atomically. After successful completion, the facade emits HikerRegistered and InvitationUsed, then returns the new hiker’s UUID.
HikerRegistered covers creation, initial ACTIVE membership and recorded waiver acceptance. InvitationUsed identifies the consumed code and the registered hiker. Event payloads must describe these changes consistently with the contracts.
The three Level 2 diagrams show consecutive phases of one registerHiker invocation. They are not separate application commands. No registration email is assumed.
[See diagram](diagrams/register-hiker-level2-events.png)

### 5.2 Update Hiker Personal Information

#### Level 1
The application receives the trusted authenticated actor and the update DTO. HikerFacade coordinates changes to that actor’s own profile. A successful update returns true. An invalid session or an actor without a hiker account returns false, following the supplied scenarios.
[See diagram](diagrams/update-personal-information-level1.png)

#### Level 2
AuthenticatedHikerResolver resolves the hiker identifier from the trusted actor and checks session validity. HikerFacade retrieves the Hiker through HikerRepository and delegates the profile change to the Hiker.
The editable fields are names, phone, home address, emergency contact information and skill level. Email, date of birth, membership, certification, organizer level, password and recorded waiver acceptance remain unchanged. Existing sign-ups are also unchanged.
After saving the updated hiker, the facade emits HikerPersonalInformationUpdated and returns true. Rejected updates do not change domain records or emit a change event. Expired or suspended membership does not block this operation.
[See diagram](diagrams/update-personal-information-level2.png)

### 5.3 Update Hiker Membership Status

#### Level 1
[See diagram](diagrams/5.3-level1.png)

#### Level 2
[See diagram](diagrams/5.3-level2.png)

### 5.4 Record Leader Certification  

#### Level 1
[See diagram](diagrams/5.4-level1.png)

#### Level 2
[See diagram](diagrams/5.4-level2.png)

### 5.5 Browse Hikes

#### Level 1
[See diagram](diagrams/5.5-level1.png)

#### Level 2
[See diagram](diagrams/5.5-level2-eligibility.png)
[See diagram](diagrams/5.5-level2-resolving-skill.png)

### 5.6 Sign Up for Hike

### 5.7 Cancel Sign-Up

### 5.8 Create Hike

### 5.9 Close Hike

### 5.10 Cancel Hike

### 5.11 Send Hike Reminder

## 6. AI Assistance Declaration
We used OpenAI Codex to help configure Gradle and prepare the Cucumber steps, test fixtures and stubs for Register Hiker and Update Personal Information. I asked it to follow the existing contracts and interfaces, fix overlapping step definitions and keep command behavior unimplemented for the initial baseline. Codex reported that compilation passed and a dry run found no undefined or ambiguous steps. All 23 scenarios failed because the commands were unavailable. Business behavior has not been verified yet. I still need to review the generated code and rerun the tests after implementation.

## 7. References