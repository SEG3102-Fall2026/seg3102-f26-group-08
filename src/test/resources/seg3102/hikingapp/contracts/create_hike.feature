Feature: createHike creates a validated hiking event

  Background:
    Given the application clock is "2026-10-10T12:00:00-04:00" in "America/Toronto"
    And trusted authenticated actor subject "organizer-bea" resolves to organizer "Bea"
    And organizer "Bea" has ADVANCED certification valid through "2027-10-10"
    And trail "Ridge" is hiking-permitted with DIFFICULT difficulty
    And the CreateHikeDto describes a hike on "2026-11-10T09:00:00-05:00" with deadline "2026-10-27T09:00:00-04:00" and capacity 12

  Scenario: Create an open hike
    When the application command createHike is invoked with that actor and CreateHikeDto
    Then the command returns a new hike identifier
    And the hike is OPEN with trail "Ridge" and capacity 12
    And the hike difficulty is DIFFICULT
    And the hike lifecycle records organizer "Bea" as the creator

  Scenario: Reject an organizer with insufficient certification
    Given organizer "Bea" has BEGINNER organizer level
    When the application command createHike is invoked with that actor and CreateHikeDto
    Then the command returns null
    And no hike is created

  Scenario: Reject a deadline more than two weeks before the hike
    Given the CreateHikeDto deadline is "2026-10-20T09:00:00-04:00"
    When the application command createHike is invoked with that actor and CreateHikeDto
    Then the command returns null
    And no hike is created
