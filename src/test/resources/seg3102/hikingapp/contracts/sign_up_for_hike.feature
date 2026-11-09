Feature: signUpForHike confirms an available place

  Scenario: Confirm an available place while more places remain
    Given the application clock is "2026-10-10T12:00:00-04:00" in "America/Toronto"
    And the sign-up fixture authenticates subject "hiker-alex" as hiker "Alex"
    And hiker "Alex" has ACTIVE membership and BEGINNER skill
    And hike "10000000-0000-0000-0000-000000000001" has difficulty "easy", status "open", capacity 3 and 0 confirmed sign-ups
    And that hike has registration deadline "2026-10-11T12:00:00-04:00"
    And hiker "Alex" is not its organizer and has no active sign-up for it
    And the SignUpForHikeDto has hikeId "10000000-0000-0000-0000-000000000001"
    When the application command signUpForHike is invoked with that actor and SignUpForHikeDto
    Then the sign-up result is a UUID
    And the sign-up is associated with hiker "Alex" and hike "10000000-0000-0000-0000-000000000001"
    And the sign-up status is CONFIRMED
    And the sign-up timestamp matches the application clock
    And the hike has 1 confirmed sign-ups and status "open"

  Scenario: Taking the last available place records the hike becoming full
    Given the application clock is "2026-10-10T12:00:00-04:00" in "America/Toronto"
    And the sign-up fixture authenticates subject "hiker-alex" as hiker "Alex"
    And hiker "Alex" has ACTIVE membership and BEGINNER skill
    And hike "10000000-0000-0000-0000-000000000002" has difficulty "easy", status "open", capacity 1 and 0 confirmed sign-ups
    And that hike has registration deadline "2026-10-11T12:00:00-04:00"
    And hiker "Alex" is not its organizer and has no active sign-up for it
    And the SignUpForHikeDto has hikeId "10000000-0000-0000-0000-000000000002"
    When the application command signUpForHike is invoked with that actor and SignUpForHikeDto
    Then the sign-up result is a UUID
    And the sign-up is associated with hiker "Alex" and hike "10000000-0000-0000-0000-000000000002"
    And the sign-up status is CONFIRMED
    And the sign-up timestamp matches the application clock
    And the hike has 1 confirmed sign-ups and status "full"
