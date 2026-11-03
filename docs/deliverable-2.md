University of Ottawa
SEG 3102 - Software Design and Architecture - Fall 2026

# The Cairn Hiking Event Management System (CAR-HMS)
Deliverable 2 

## Team 8
Joshua Fong Suk Koon- 300326710
Alae Kabir - 300357880
Sonja Jovic- 300360198 (sonja-jovic)
Ipinolywa Hezekiah Shobayo- 300381875
Lina EL Yacoubi- 300350357 (LinaElYacoubi)

Submitted to: Boqi Chen
Date: November 8, 2026



## 1. Executive summary
This document presents the domain design and implementation approach for the Cairn Hiking Event Management System (CAR-HMS). It is intended for the course instructor, teaching assistants and project team. It covers the domain models, tactical design decisions and Level 1 and Level 2 use case realizations for hiker management, hike browsing and lifecycle, registrations, waitlists and reminders, together with the Kotlin implementation and executable Cucumber contracts described by Deliverable 2.

### 1.1 Team and roles
The table records the current task allocation. Each feature owner handles the design, implementation, Cucumber steps and required test stubs for their features. Confirm the remaining names and update this table to reflect actual contributions before submission.
| Member | Assigned features | Shared responsibilities |
|---|---|---|
| Lina El Yacoubi | Register Hiker; Update Personal Information | Shared Hiker model with Person 2; executive summary |
| Person 2 | Membership status; leader certification; Browse Hikes | Shared Hiker model; Trail and Reporting model coverage |
| Person 3 | Create Hike; Close Hike; Cancel Hike | Shared Hike lifecycle model with Person 4 |
| Person 4 | Sign Up for Hike; Cancel Sign-Up | Sign-up and waitlist model; promotion cases |
| Person 5 | Send Hike Reminder | Shared test support; integration; report assembly; CI bonus setup |

## 2. Assumptions and design choices

- We assume that HikerFacade coordinates registration and personal information update and that invitation records are managed within the same module. In this proposed design, Hiker stores the email and password hash. This ownership must be confirmed with the team if accounts or invitations are assigned to another module.

- Hiker and Invitation are separate aggregate roots. Hiker contains PersonalInformation and WaiverAcceptance value objects. Invitation is identified by its code.

- Password hashing uses an injected service. Registration time comes from an injectable application clock. A person aged exactly 18 is an adult. A minor must provide a guardian name and guardian waiver acceptance in addition to their own waiver acceptance following the supplied registration scenarios.

- We assume that creating the hiker and consuming the invitation form one atomic operation. If either change fails, neither is kept. Domain events are published after successful completion. The implementation must also prevent concurrent reuse of an invitation and duplicate email registration; two save calls alone do not guarantee these properties.

- Personal information updates identify the target from the trusted authenticated actor. Expired or suspended membership does not prevent the update. The notes in the diagrams describe processing and state changes; they are not additional method calls. Method and event names were chosen for this design.

## 3. Domain model for registration and personal information
Hiker is an entity identified by a UUID and is an aggregate root. PersonalInformation holds the profile fields. WaiverAcceptance records consent and its time, including guardian information when required. These value objects belong to the Hiker aggregate. Invitation is a separate aggregate root identified by its code and records whether it has been used.
Guardian fields and guardian acceptance time are optional for adults. The Kotlin model must represent that optionality. Updating PersonalInformation preserves the date of birth. Email, password, membership and recorded waiver acceptance remain unchanged.
Figure 1. Hiker domain model
![Figure 1. Hiker domain model](diagrams/hiker-domain.png)


## 4. Register Hiker
### 4.1 Level 1
The visitor submits RegisterHikerDto to RegisterHikerApplication. The application delegates registration to HikerFacade. Successful registration returns the new hiker’s UUID. An invalid invitation, duplicate email or invalid registration information results in null, following the supplied contract scenarios.
Figure 2. Register Hiker: Level 1
![Figure 2. Register Hiker: Level 1](diagrams/register-hiker-level1.png)

### 4.2 Level 2: validation
HikerFacade retrieves the invitation using InvitationRepository and checks email uniqueness using HikerRepository. RegistrationValidationService checks the invitation, required fields, age and waiver requirements. If validation fails, the command returns null without saving a hiker, consuming the invitation or emitting a change event.
Figure 3. Register Hiker: Level 2 validation
![Figure 3. Register Hiker: Level 2 validation](diagrams/register-hiker-level2-validation.png)

### 4.3 Level 2: hiker creation
After validation succeeds, HikerFactory creates a Hiker with a new UUID, a password hash, the supplied personal information, recorded waiver acceptance and ACTIVE membership. HikerRepository saves the new aggregate. The operation continues with invitation consumption before reporting success.
This phase runs only after validation succeeds. Registration then continues with invitation consumption in Phase C. Creating the hiker and consuming the invitation must succeed together; otherwise, neither change is kept. Success is returned and domain events are published only after both changes complete.
Figure 4. Register Hiker: Level 2 creation
![Figure 4. Register Hiker: Level 2 creation](diagrams/register-hiker-level2-creation.png)

### 4.4 Level 2: invitation consumption and domain events
HikerFacade asks the Invitation to mark itself used and saves it through InvitationRepository. Hiker creation and invitation consumption must complete atomically. After successful completion, the facade emits HikerRegistered and InvitationUsed, then returns the new hiker’s UUID.
HikerRegistered covers creation, initial ACTIVE membership and recorded waiver acceptance. InvitationUsed identifies the consumed code and the registered hiker. Event payloads must describe these changes consistently with the contracts.
The three Level 2 diagrams show consecutive phases of one registerHiker invocation. They are not separate application commands. No registration email is assumed.
Figure 5. Register Hiker: Level 2 invitation consumption and events
![Figure 5. Register Hiker: Level 2 invitation consumption and events](diagrams/register-hiker-level2-events.png)

## 5. Update Hiker Personal Information
### 5.1 Level 1
The application receives the trusted authenticated actor and the update DTO. HikerFacade coordinates changes to that actor’s own profile. A successful update returns true. An invalid session or an actor without a hiker account returns false, following the supplied scenarios.
Figure 6. Update Personal Information: Level 1
![Figure 6. Update Personal Information: Level 1](diagrams/update-personal-information-level1.png)

### 5.2 Level 2
AuthenticatedHikerResolver resolves the hiker identifier from the trusted actor and checks session validity. HikerFacade retrieves the Hiker through HikerRepository and delegates the profile change to the Hiker.
The editable fields are names, phone, home address, emergency contact information and skill level. Email, date of birth, membership, certification, organizer level, password and recorded waiver acceptance remain unchanged. Existing sign-ups are also unchanged.
After saving the updated hiker, the facade emits HikerPersonalInformationUpdated and returns true. Rejected updates do not change domain records or emit a change event. Expired or suspended membership does not block this operation.
Figure 7. Update Personal Information: Level 2
![Figure 7. Update Personal Information: Level 2](diagrams/update-personal-information-level2.png)


## 6. AI assistance declaration
## Lina:
I used OpenAI Codex to help configure Gradle and prepare the Cucumber steps, test fixtures and stubs for Register Hiker and Update Personal Information. I asked it to follow the existing contracts and interfaces, fix overlapping step definitions and keep command behavior unimplemented for the initial baseline. Codex reported that compilation passed and a dry run found no undefined or ambiguous steps. All 23 scenarios failed because the commands were unavailable. Business behavior has not been verified yet. I still need to review the generated code and rerun the tests after implementation.


## 7. References





