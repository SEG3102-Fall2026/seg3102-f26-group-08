Feature: signUpForHike confirms a place or appends to the waitlist

  Background:
    Given the application clock is "2026-10-10T12:00:00-04:00" in "America/Toronto"
    And trusted authenticated actor subject "hiker-alex" resolves to hiker "Alex"
    And hiker "Alex" has ACTIVE membership and BEGINNER skill
    And hike "10000000-0000-0000-0000-000000000001" has difficulty "easy", status "open", capacity 2 and 0 confirmed sign-ups
    And that hike has registration deadline "2026-10-11T12:00:00-04:00"
    And hiker "Alex" is not its organizer and has no active sign-up for it
    And the SignUpForHikeDto has hikeId "10000000-0000-0000-0000-000000000001"

  Scenario: Confirm an available place while more places remain
    Given the hike has 0 confirmed sign-ups
    When the application command signUpForHike is invoked with that actor and SignUpForHikeDto
    Then a new CONFIRMED sign-up is created with a returned UUID
    And the sign-up is associated with hiker "Alex" and the selected hike
    And its sign-up time is "2026-10-10T12:00:00-04:00"
    And the hike has 1 confirmed sign-up and status "open"
    And an email confirming the sign-up is attempted to hiker "Alex"

  Scenario: Taking the last available place records the hike becoming full
    Given the hike has 1 confirmed sign-up
    When the application command signUpForHike is invoked with that actor and SignUpForHikeDto
    Then a new CONFIRMED sign-up is created with a returned UUID
    And the sign-up is associated with hiker "Alex" and the selected hike
    And its sign-up time is "2026-10-10T12:00:00-04:00"
    And the hike has 2 confirmed sign-ups and status "full"
    And a lifecycle record for the selected hike stores the transition from "open" to "full"
    And that lifecycle record identifies authenticated hiker "Alex" with actor subject "hiker-alex" as its performer
    And an email confirming the sign-up is attempted to hiker "Alex"

  Scenario: Append to a full hike's waitlist
    Given the hike is full with 2 confirmed sign-ups
    And "Bea" and "Cam" are waitlisted in that order
    When the application command signUpForHike is invoked with that actor and SignUpForHikeDto
    Then a new WAITLISTED sign-up is created with a returned UUID
    And the sign-up is associated with hiker "Alex" and the selected hike
    And its sign-up time is "2026-10-10T12:00:00-04:00"
    And the waitlist order is "Bea, Cam, Alex"
    And the hike remains full with 2 confirmed sign-ups
    And an email giving waitlist position 3 is attempted to hiker "Alex"

  Scenario: A previously cancelled hiker rejoins at the end
    Given the hike is full with 2 confirmed sign-ups
    And "Bea" and "Cam" are waitlisted in that order
    And hiker "Alex" has an earlier CANCELLED sign-up for that hike
    When the application command signUpForHike is invoked with that actor and SignUpForHikeDto
    Then a new WAITLISTED sign-up is created for "Alex" at position 3
    And the earlier sign-up remains CANCELLED
    And the new sign-up time is "2026-10-10T12:00:00-04:00"
    And an email giving waitlist position 3 is attempted

  Scenario Outline: Enforce the skill eligibility limit
    Given hiker "Alex" has <skill> skill
    And the hike has difficulty "<difficulty>"
    When the application command signUpForHike is invoked with that actor and SignUpForHikeDto
    Then the sign-up is <outcome>

    Examples:
      | skill        | difficulty     | outcome                           |
      | BEGINNER     | easy           | confirmed and associated with Alex |
      | BEGINNER     | moderate       | confirmed and associated with Alex |
      | BEGINNER     | difficult      | rejected without changing state   |
      | INTERMEDIATE | difficult      | confirmed and associated with Alex |
      | INTERMEDIATE | most difficult | rejected without changing state   |
      | ADVANCED     | easy           | confirmed and associated with Alex |
      | ADVANCED     | most difficult | confirmed and associated with Alex |
      | EXPERT       | most difficult | confirmed and associated with Alex |

  Scenario Outline: Reject expired or suspended membership
    Given hiker "Alex" has <membership> membership
    When the application command signUpForHike is invoked with that actor and SignUpForHikeDto
    Then sign-up is rejected with a null result
    And no sign-up is created and hike state is unchanged
    And no result email is attempted

    Examples:
      | membership |
      | EXPIRED    |
      | SUSPENDED  |

  Scenario Outline: Reject a duplicate active sign-up
    Given hiker "Alex" already has a <status> sign-up for that hike
    When the application command signUpForHike is invoked with that actor and SignUpForHikeDto
    Then sign-up is rejected with a null result
    And the existing sign-up and hike state are unchanged
    And no result email is attempted

    Examples:
      | status     |
      | CONFIRMED  |
      | WAITLISTED |

  Scenario: Reject the organizer of the selected hike
    Given hiker "Alex" is the organizer of that hike
    When the application command signUpForHike is invoked with that actor and SignUpForHikeDto
    Then sign-up is rejected with a null result
    And no sign-up is created and the organizer occupies no participant place

  Scenario: Reject an administrator actor
    Given trusted authenticated actor subject "admin-morgan" resolves to an administrator with no hiker account
    When the application command signUpForHike is invoked with that actor and SignUpForHikeDto
    Then sign-up is rejected with a null result
    And no sign-up is created and hike state is unchanged

  Scenario: Accept a sign-up one second before the registration deadline
    Given the application clock is "2026-10-11T11:59:59-04:00" in "America/Toronto"
    When the application command signUpForHike is invoked with that actor and SignUpForHikeDto
    Then a new CONFIRMED sign-up is created with a returned UUID
    And the sign-up is associated with hiker "Alex" and the selected hike
    And its sign-up time is "2026-10-11T11:59:59-04:00"
    And the hike remains open with 1 confirmed sign-up
    And an email confirming the sign-up is attempted to hiker "Alex"

  Scenario Outline: Reject sign-ups at or after the registration deadline even if the hike has not closed
    Given the application clock is "<now>" in "America/Toronto"
    And the scheduled Close Hike action has not yet run
    When the application command signUpForHike is invoked with that actor and SignUpForHikeDto
    Then sign-up is rejected with a null result
    And all sign-ups and hike state are unchanged
    And no result email is attempted

    Examples:
      | now                       |
      | 2026-10-11T12:00:00-04:00 |
      | 2026-10-11T12:00:01-04:00 |

  Scenario Outline: Reject non-registerable hike states
    Given the hike status is "<status>"
    When the application command signUpForHike is invoked with that actor and SignUpForHikeDto
    Then sign-up is rejected with a null result
    And no sign-up is created and hike state is unchanged

    Examples:
      | status    |
      | closed    |
      | cancelled |
      | completed |

  Scenario Outline: Email failure preserves successful sign-up
    Given the hike has status "<before>" and <count> confirmed sign-ups
    And the email service will fail on the next attempt
    When the application command signUpForHike is invoked with that actor and SignUpForHikeDto
    Then the created sign-up remains <result> and its UUID is returned
    And the hike status is "<after>"
    And the notification failure is logged

    Examples:
      | before | count | result     | after |
      | open   | 1     | CONFIRMED  | full  |
      | full   | 2     | WAITLISTED | full  |

  Scenario: Reject an actor whose authenticated session is no longer valid
    Given the trusted actor's authenticated session has expired
    When the application command signUpForHike is invoked with that actor and SignUpForHikeDto
    Then sign-up is rejected with a null result
    And no domain records change and no notification is attempted

