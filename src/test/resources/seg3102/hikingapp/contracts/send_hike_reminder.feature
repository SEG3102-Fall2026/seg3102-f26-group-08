Feature: sendHikeReminder notifies confirmed hikers

  Background:
    Given the application clock is "2026-11-09T09:00:00-05:00" in "America/Toronto"
    And hike "Ridge" is not cancelled and starts at "2026-11-10T09:00:00-05:00"
    And hike "Ridge" has 2 confirmed sign-ups
    And the SendHikeReminderDto identifies hike "Ridge"

  Scenario: Send a reminder with a weather warning
    Given the weather service forecasts snow at the trail starting point
    When the application command sendHikeReminder is invoked with SendHikeReminderDto
    Then the command returns true
    And reminder emails are attempted for all confirmed hikers
    And each reminder includes a snow warning
    And the reminder is recorded as sent by "System"

  Scenario: Send a reminder when weather is unavailable
    Given the weather service is unavailable
    When the application command sendHikeReminder is invoked with SendHikeReminderDto
    Then the command returns true
    And reminder emails are attempted without a weather warning
    And the forecast failure is logged

  Scenario: Do not send a duplicate reminder
    Given the reminder for "Ridge" was already recorded as sent
    When the application command sendHikeReminder is invoked with SendHikeReminderDto
    Then the command returns false
    And no reminder email is attempted

  Scenario: Reject a cancelled hike
    Given hike "Ridge" is CANCELLED
    When the application command sendHikeReminder is invoked with SendHikeReminderDto
    Then the command returns false
    And no reminder email is attempted

  Scenario: Reject a hike that is not exactly 24 hours away
    Given the application clock is "2026-11-09T08:59:00-05:00" in "America/Toronto"
    When the application command sendHikeReminder is invoked with SendHikeReminderDto
    Then the command returns false
    And no reminder email is attempted
