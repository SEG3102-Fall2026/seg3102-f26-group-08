Feature: cancelSignUp cancels an owned sign-up and manages the freed place

  Background:
    Given the application clock is "2026-10-10T12:00:00-04:00" in "America/Toronto"
    And the cancellation fixture authenticates subject "hiker-alex" as hiker "Alex"
    And hike "Ridge" is full with capacity 2 and 2 confirmed sign-ups
    And hike "Ridge" has registration deadline "2026-10-11T12:00:00-04:00"
    And sign-up "20000000-0000-0000-0000-000000000001" belongs to "Alex" and "Ridge" and is CONFIRMED
    And the CancelSignUpDto has signUpId "20000000-0000-0000-0000-000000000001"

  Scenario: Promote the first waitlisted hiker when a confirmed place opens
    Given "Bea" and "Cam" are waitlisted for "Ridge" in that order
    When the application command cancelSignUp is invoked with that actor and CancelSignUpDto
    Then the command returns true
    And Alex's sign-up becomes CANCELLED and remains associated with Alex and Ridge
    And Bea's existing sign-up becomes CONFIRMED and remains associated with Bea and Ridge
    And Bea's original sign-up time is preserved
    And Cam remains WAITLISTED at position 1
    And hike "Ridge" remains full with 2 confirmed sign-ups
    And an email notifying Bea of promotion is attempted

  Scenario: Reopen a full hike when no waitlisted hiker fills the place
    Given hike "Ridge" has no waitlisted sign-ups
    When the application command cancelSignUp is invoked with that actor and CancelSignUpDto
    Then the command returns true
    And Alex's sign-up becomes CANCELLED
    And hike "Ridge" has 1 confirmed sign-up and becomes open
    And a lifecycle record for hike "Ridge" stores the transition from "full" to "open"
    And that lifecycle record identifies cancelling authenticated hiker "Alex" with actor subject "hiker-alex" as its performer
    And no promotion email is attempted

  Scenario: Cancel a confirmed sign-up from an open hike
    Given hike "Ridge" is open with capacity 3 and 2 confirmed sign-ups
    And hike "Ridge" has no waitlisted sign-ups
    When the application command cancelSignUp is invoked with that actor and CancelSignUpDto
    Then the command returns true
    And Alex's sign-up becomes CANCELLED
    And hike "Ridge" remains open with 1 confirmed sign-up

  Scenario: Cancel a waitlisted sign-up without freeing a confirmed place
    Given Alex's sign-up is WAITLISTED
    And the waitlist order is "Bea, Alex, Cam"
    And the 2 confirmed sign-ups belong to other hikers
    When the application command cancelSignUp is invoked with that actor and CancelSignUpDto
    Then the command returns true
    And Alex's sign-up becomes CANCELLED
    And the waitlist order is "Bea, Cam"
    And no waitlisted sign-up is promoted
    And hike "Ridge" remains full with 2 confirmed sign-ups
    And no promotion email is attempted

  Scenario: A suspended hiker may cancel an existing sign-up
    Given hiker "Alex" has SUSPENDED membership
    And hike "Ridge" has no waitlisted sign-ups
    When the application command cancelSignUp is invoked with that actor and CancelSignUpDto
    Then the command returns true
    And Alex's sign-up becomes CANCELLED
    And hike "Ridge" becomes open
    And a lifecycle record for hike "Ridge" stores the transition from "full" to "open"
    And that lifecycle record identifies cancelling authenticated hiker "Alex" with actor subject "hiker-alex" as its performer

  Scenario: Reject cancellation of another hiker's sign-up
    Given the cancellation fixture authenticates subject "hiker-cam" as hiker "Cam"
    When the application command cancelSignUp is invoked with that actor and CancelSignUpDto
    Then the command returns false
    And all sign-ups and hike state are unchanged
    And no promotion email is attempted

  Scenario Outline: Reject cancellations at or after the registration deadline even if the hike has not closed
    Given the application clock is "<now>" in "America/Toronto"
    And the scheduled Close Hike action has not yet run
    And "Bea" is waitlisted for "Ridge"
    When the application command cancelSignUp is invoked with that actor and CancelSignUpDto
    Then the command returns false
    And all sign-ups and hike state are unchanged
    And Alex remains CONFIRMED and Bea remains WAITLISTED
    And hike "Ridge" remains full
    And no promotion email is attempted

    Examples:
      | now                       |
      | 2026-10-11T12:00:00-04:00 |
      | 2026-10-11T12:00:01-04:00 |

  Scenario: Cancellation one second before the deadline is allowed
    Given the application clock is "2026-10-11T11:59:59-04:00" in "America/Toronto"
    And hike "Ridge" has no waitlisted sign-ups
    When the application command cancelSignUp is invoked with that actor and CancelSignUpDto
    Then the command returns true
    And Alex's sign-up becomes CANCELLED
    And hike "Ridge" becomes open
    And a lifecycle record for hike "Ridge" stores the transition from "full" to "open"
    And that lifecycle record identifies cancelling authenticated hiker "Alex" with actor subject "hiker-alex" as its performer

  Scenario Outline: Reject a hike that no longer accepts cancellations
    Given hike "Ridge" has status "<status>"
    And "Bea" is waitlisted for "Ridge"
    When the application command cancelSignUp is invoked with that actor and CancelSignUpDto
    Then the command returns false
    And all sign-ups and hike state are unchanged
    And no waitlisted sign-up is promoted

    Examples:
      | status    |
      | closed    |
      | cancelled |
      | completed |

  Scenario: Reject a previously cancelled sign-up
    Given sign-up "20000000-0000-0000-0000-000000000099" does not exist
    When the application command cancelSignUp is invoked with that actor and CancelSignUpDto
    Then the command returns false
    And all sign-ups and hike state are unchanged

  Scenario: Reject a nonexistent sign-up
    Given sign-up "20000000-0000-0000-0000-000000000001" does not exist
    When the application command cancelSignUp is invoked with that actor and CancelSignUpDto
    Then the command returns false
    And all sign-ups and hike state are unchanged

  Scenario: Failed promotion email preserves cancellation and promotion
    Given "Bea" is first on the waitlist for "Ridge"
    And the email service will fail on the next attempt
    When the application command cancelSignUp is invoked with that actor and CancelSignUpDto
    Then the command returns true
    And Alex's sign-up remains CANCELLED
    And Bea's sign-up remains CONFIRMED
    And hike "Ridge" remains full with 2 confirmed sign-ups
    And the notification failure is logged

  Scenario: Reject an actor whose authenticated session is no longer valid
    Given the cancellation fixture's authenticated session has expired
    When the application command cancelSignUp is invoked with that actor and CancelSignUpDto
    Then the command returns false
    And no domain records change and no notification is attempted

