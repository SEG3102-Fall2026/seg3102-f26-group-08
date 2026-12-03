## Assumptions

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

## Architecture justification

### Authentication and authorization

CAR-HMS uses Spring Security to authenticate users and enforce authorization rules on backend endpoints. Users sign in with their email address and password. Passwords are protected using BCrypt through the injected password-hashing service; plain-text passwords are not stored.

The application uses session-based authentication. Following a successful login, the authenticated security context is associated with the user's HTTP session. This allows authentication to be maintained across subsequent requests and browser refreshes while the session remains valid. Signing out invalidates the session.

Authorization is role-based. Public access is provided for the required browsing and hiker-registration functionality, while account-management and other protected operations require authentication and the appropriate role. Hikers can update their own personal information. Membership-status and leader-certification changes are restricted to administrators. Other team members' endpoint requirements must be reflected in the corresponding security rules.

The backend obtains the current actor from the authenticated security context rather than trusting a hiker identity supplied by the frontend. Unauthenticated requests are rejected with HTTP 401, while authenticated users who lack the required role are rejected with HTTP 403.

### Confidentiality of hiker information

Hiker information is protected through authentication, role-based authorization, and ownership checks. A hiker's profile operations use the identity associated with the authenticated session, preventing the user from selecting another hiker's account simply by changing an identifier in a request.

Only administrators can perform membership-status and certification updates. These permissions are enforced by the backend; hiding administrative controls in the frontend is not treated as a security boundary.

Passwords are stored as BCrypt hashes rather than plain-text values. Hiker profile responses contain the information needed by the frontend and do not expose password hashes. Together, these measures restrict access to hiker information and account-management operations according to the user's identity and role.

## User experience design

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

## Bonus feature: Hiking map

| Change | Reason |
|---|---|
| Added an optional `MeetingPoint` (latitude, longitude) to `Hike` | The organizer needs to record where the group meets. If none is picked, the trail's starting point is used. |
| Added `meetingPoint` to `CreateHikeDto` | To pass the organizer's choice from the UI to the domain. |
| Added 3 scenarios to `create_hike.feature`: with a meeting point, without one, and invalid coordinates | The createHike contract changed, so it needs to cover the new cases. |
| Map code goes through a `MapProvider` interface, and Leaflet is only used in one adapter file | Changing the map provider only changes that adapter. |
| Trail route shown on a map wherever a trail appears | New members don't know where the trails are. |
| Meeting point picker added to the Create Hike form | The organizer picks the meeting point on the map. |

The domain and application layers only store coordinates and don't know about the map provider.

## Generative AI declaration

Alae Kabir: I used ChatGPT (GPT-6) to help implement the Security and Hiker Account Management functionality. I asked it to follow the existing project structure and application contracts, and to help implement Spring Security, email and password authentication, session management, BCrypt password hashing, and authenticated actor resolution. I also used it to implement hiker registration, personal information updates, administrator-only membership status and certification updates, and the corresponding Angular login, registration, profile, and administrator pages. I reviewed and tested the generated code, resolved compilation and integration issues, and verified the implementation by running `.\gradlew test` successfully and manually testing registration, login, session persistence, profile updates, membership status changes, certification updates, and role-based access restrictions.

Lina El Yacoubi:

Ipinoluwa Hezekiah Shobayo:

Joshua Fong Suk Koon:

Sonja Jovic: I used ChatGPT (GPT-6.2) to help with the implementation of my code. This included database persistence, trail usage reporting, Docker deployment and documentation. I verified the implementation by running the Gradle tests, Cucumber contracts, Angular build, Docker Compose, and manually testing report generation and database persistence.
