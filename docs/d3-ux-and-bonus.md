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
