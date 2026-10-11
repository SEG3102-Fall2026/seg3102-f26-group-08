Feature: closeHike closes a hike after its registration deadline

  Background:
    Given the application clock is "2026-10-27T09:01:00-04:00" in "America/Toronto"
    And hike "Ridge" is OPEN
    And hike "Ridge" has registration deadline "2026-10-27T09:00:00-04:00"
    And the CloseHikeDto identifies hike "Ridge"

  Scenario: Scheduler closes an open hike
    When the application command closeHike is invoked with CloseHikeDto
    Then the command returns true
    And hike "Ridge" becomes CLOSED
    And the lifecycle record identifies "System" as the performer

  Scenario: Do not promote waitlisted hikers when closing
    Given hike "Ridge" is FULL with a full confirmed list and waitlisted hikers
    When the application command closeHike is invoked with CloseHikeDto
    Then the command returns true
    And all waitlisted hikers remain WAITLISTED
    And no promotion email is attempted

  Scenario: Reject closing before the deadline
    Given the application clock is "2026-10-26T09:00:00-04:00" in "America/Toronto"
    When the application command closeHike is invoked with CloseHikeDto
    Then the command returns false
    And hike "Ridge" remains OPEN
