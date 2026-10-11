Feature: browseHikes lists upcoming open and full hikes

  Background:
    Given the application clock is "2026-10-10T12:00:00-04:00" in "America/Toronto"
    And upcoming hikes include open hike "Pine" on trail "Pine Trail"
    And upcoming hikes include full hike "Ridge" on trail "Ridge Trail"
    And a cancelled hike "Old Ridge" is not browseable

  Scenario: Visitor browses upcoming hikes
    Given the BrowseHikesDto has no search criteria and no authenticated actor
    When the application command browseHikes is invoked with BrowseHikesDto
    Then the results include "Pine" and "Ridge" sorted by start time
    And the results do not include "Old Ridge"
    And the full hike "Ridge" shows 0 remaining spots

  Scenario: Combine search criteria
    Given the BrowseHikesDto trail name is "ridge" and start date is "2026-11-10"
    When the application command browseHikes is invoked with BrowseHikesDto
    Then the results include only hikes matching both criteria
    And trail name matching is case-insensitive and partial

  Scenario: Show eligible hikes to a signed-in hiker
    Given authenticated actor subject "hiker-alex" resolves to a hiker with BEGINNER skill
    And the BrowseHikesDto has that actor
    When the application command browseHikes is invoked with BrowseHikesDto
    Then the results include hikes no more than one difficulty level above BEGINNER
