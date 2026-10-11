Feature: cancelHike permanently cancels a future hike

  Background:
    Given the application clock is "2026-10-10T12:00:00-04:00" in "America/Toronto"
    And trusted authenticated actor subject "organizer-bea" resolves to organizer "Bea"
    And hike "Ridge" is OPEN and starts at "2026-11-10T09:00:00-05:00"
    And the CancelHikeDto has reason "Unsafe trail conditions"

  Scenario: Organizer cancels a hike and its sign-ups
    Given hike "Ridge" has 2 confirmed and 1 waitlisted sign-up
    When the application command cancelHike is invoked with that actor and CancelHikeDto
    Then the command returns true
    And hike "Ridge" becomes CANCELLED permanently
    And all sign-ups for "Ridge" become CANCELLED
    And the cancellation lifecycle record stores reason "Unsafe trail conditions"
    And cancellation emails are attempted for all affected hikers

  Scenario: Reject cancellation with an empty reason
    Given the CancelHikeDto reason is empty
    When the application command cancelHike is invoked with that actor and CancelHikeDto
    Then the command returns false
    And hike "Ridge" remains OPEN

  Scenario: Reject an unauthorized actor
    Given trusted authenticated actor subject "hiker-alex" resolves to hiker "Alex"
    When the application command cancelHike is invoked with that actor and CancelHikeDto
    Then the command returns false
    And hike "Ridge" remains OPEN
