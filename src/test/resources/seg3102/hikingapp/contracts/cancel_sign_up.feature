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
    And Cam remains WAITLISTED at position 1
    And hike "Ridge" remains full with 2 confirmed sign-ups

  Scenario: Cancel a waitlisted sign-up without freeing a confirmed place
    Given Alex's sign-up is WAITLISTED
    When the application command cancelSignUp is invoked with that actor and CancelSignUpDto
    Then the command returns true
    And Alex's sign-up becomes CANCELLED

  Scenario: Reject cancellation of another hiker's sign-up
    Given the cancellation fixture authenticates subject "hiker-cam" as hiker "Cam"
    When the application command cancelSignUp is invoked with that actor and CancelSignUpDto
    Then the command returns false
    And the cancellation records remain unchanged

  Scenario Outline: Reject cancellations at or after the registration deadline
    Given the application clock is "<now>" in "America/Toronto"
    And "Bea" is waitlisted for "Ridge"
    When the application command cancelSignUp is invoked with that actor and CancelSignUpDto
    Then the command returns false
    And Alex remains CONFIRMED and Bea remains WAITLISTED
    And hike "Ridge" remains full

    Examples:
      | now                       |
      | 2026-10-11T12:00:00-04:00 |
      | 2026-10-11T12:00:01-04:00 |

  Scenario: Reject a previously cancelled sign-up
    Given Alex's sign-up is already CANCELLED
    When the application command cancelSignUp is invoked with that actor and CancelSignUpDto
    Then the command returns false
    And Alex's sign-up remains CANCELLED

  Scenario: Reject a nonexistent sign-up
    Given sign-up "20000000-0000-0000-0000-000000000099" does not exist
    And the CancelSignUpDto has signUpId "20000000-0000-0000-0000-000000000099"
    When the application command cancelSignUp is invoked with that actor and CancelSignUpDto
    Then the command returns false

  Scenario: Reject an actor whose authenticated session is no longer valid
    Given the cancellation fixture's authenticated session has expired
    When the application command cancelSignUp is invoked with that actor and CancelSignUpDto
    Then the command returns false
    And the cancellation records remain unchanged
