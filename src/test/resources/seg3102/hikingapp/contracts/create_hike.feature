Feature: createHike creates a validated hiking event

  Background:
    Given the application clock is "2026-10-10T12:00:00-04:00" in "America/Toronto"
    And trusted authenticated actor subject "organizer-bea" resolves to organizer "Bea"
    And organizer "Bea" has ADVANCED certification valid through "2027-10-10"
    And trail "Ridge" is hiking-permitted with DIFFICULT difficulty and is open year-round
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

  Scenario: Reject a hike outside the trail season
    Given trail "Ridge" is open only during summer
    And the CreateHikeDto describes a hike on "2026-12-10T09:00:00-05:00"
    When the application command createHike is invoked with that actor and CreateHikeDto
    Then the command returns null
    And no hike is created

  Scenario: Reject an expired certification
    Given organizer "Bea" has a certification that expires on "2026-11-01"
    And the CreateHikeDto describes a hike on "2026-11-10T09:00:00-05:00"
    When the application command createHike is invoked with that actor and CreateHikeDto
    Then the command returns null
    And no hike is created

  Scenario: Reject a trail that is not hiking-permitted
    Given trail "Ridge" is not hiking-permitted
    When the application command createHike is invoked with that actor and CreateHikeDto
    Then the command returns null
    And no hike is created

  Scenario: Reject a deadline more than two weeks before the hike
    Given the CreateHikeDto deadline is "2026-10-20T09:00:00-04:00"
    When the application command createHike is invoked with that actor and CreateHikeDto
    Then the command returns null
    And no hike is created

  Scenario: Reject a deadline after the hike starts
    Given the CreateHikeDto deadline is "2026-11-10T10:00:00-05:00"
    When the application command createHike is invoked with that actor and CreateHikeDto
    Then the command returns null
    And no hike is created

  Scenario: Reject a hiker without organizer certification
    Given trusted authenticated actor subject "hiker-alex" resolves to hiker "Alex" without organizer certification
    When the application command createHike is invoked with that actor and CreateHikeDto
    Then the command returns null
    And no hike is created

  Scenario: Create a hike with a meeting point
    Given the CreateHikeDto meeting point is latitude 45.4655 and longitude -75.809
    When the application command createHike is invoked with that actor and CreateHikeDto
    Then the command returns a new hike identifier
    And the hike meeting point is latitude 45.4655 and longitude -75.809

  Scenario: Create a hike without a meeting point
    When the application command createHike is invoked with that actor and CreateHikeDto
    Then the command returns a new hike identifier
    And the hike has no meeting point of its own

  Scenario: Reject a meeting point with invalid coordinates
    Given the CreateHikeDto meeting point is latitude 95.0 and longitude -75.809
    When the application command createHike is invoked with that actor and CreateHikeDto
    Then the command returns null
    And no hike is created
