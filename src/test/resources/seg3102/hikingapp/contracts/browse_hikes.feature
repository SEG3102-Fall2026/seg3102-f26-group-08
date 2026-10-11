Feature: browseHikes lists upcoming open and full hikes

  Background:
    Given the application clock is "2026-10-10T12:00:00-04:00" in "America/Toronto"
    And upcoming open hike "Pine" on trail "Pine Trail" with difficulty BEGINNER and start date "2026-11-05"
    And upcoming full hike "Ridge" on trail "Ridge Trail" with difficulty ADVANCED and start date "2026-11-10"
    And upcoming open hike "Moderate Ridge" on trail "Ridge Trail" with difficulty INTERMEDIATE and start date "2026-11-10"
    And a cancelled hike "Old Ridge" is not browseable

  Scenario: Visitor browses upcoming hikes
    Given the BrowseHikesDto has no search criteria and no authenticated actor
    When the application command browseHikes is invoked with BrowseHikesDto
    Then the results include "Pine", "Ridge", and "Moderate Ridge" sorted by start time
    And the results do not include "Old Ridge"
    And the full hike "Ridge" shows 0 remaining spots
    And each result includes its eligibility flag

  Scenario: Combine search criteria
    Given the BrowseHikesDto trail name is "ridge", start date is "2026-11-10", and difficulty is INTERMEDIATE
    When the application command browseHikes is invoked with BrowseHikesDto
    Then the results include only "Moderate Ridge"
    And trail name matching is case-insensitive and partial

  Scenario: Keep non-eligible hikes visible for a signed-in hiker
    Given authenticated actor subject "hiker-alex" resolves to a hiker with BEGINNER skill
    And the BrowseHikesDto has that actor and no search criteria
    When the application command browseHikes is invoked with BrowseHikesDto
    Then the results include "Pine", "Moderate Ridge", and "Ridge"
    And "Pine" is marked eligible
    And "Moderate Ridge" is marked eligible
    And "Ridge" is marked not eligible

  Scenario: Show eligible hikes to a signed-in hiker
    Given authenticated actor subject "hiker-alex" resolves to a hiker with BEGINNER skill
    And the BrowseHikesDto has that actor
    When the application command browseHikes is invoked with BrowseHikesDto
    Then the results include hikes no more than one difficulty level above BEGINNER
