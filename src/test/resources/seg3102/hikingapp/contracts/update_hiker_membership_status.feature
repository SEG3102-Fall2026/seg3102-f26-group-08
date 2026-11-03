Feature: updateHikerMembershipStatus changes membership only for an administrator

  Background:
    Given administrator "Morgan" is authenticated with actor subject "admin-morgan"
    And hiker "30000000-0000-0000-0000-000000000001" exists with ACTIVE membership
    And that hiker has one CONFIRMED sign-up and one WAITLISTED sign-up
    And the UpdateHikerMembershipStatusDto has hikerId "30000000-0000-0000-0000-000000000001"

  Scenario Outline: Explicitly change membership
    Given membershipStatus in the UpdateHikerMembershipStatusDto is <status>
    When the application command updateHikerMembershipStatus is invoked with that actor and UpdateHikerMembershipStatusDto
    Then the administration command returns true
    And the target hiker's membershipStatus becomes <status>
    And the existing CONFIRMED and WAITLISTED sign-ups and their associations are unchanged
    And the hiker's personal information, skill, certification and organizer level are unchanged
    And the hiker is ineligible for new sign-ups

    Examples:
      | status    |
      | EXPIRED   |
      | SUSPENDED |

  Scenario: Restore active membership
    Given the target hiker has EXPIRED membership
    And membershipStatus in the UpdateHikerMembershipStatusDto is ACTIVE
    When the application command updateHikerMembershipStatus is invoked with that actor and UpdateHikerMembershipStatusDto
    Then the administration command returns true
    And the target hiker's membershipStatus becomes ACTIVE
    And existing sign-ups are unchanged
    And membership no longer blocks new sign-ups subject to the other eligibility rules

  Scenario: Reject a hiker changing their own membership
    Given trusted authenticated actor subject "hiker-alex" resolves to the target hiker
    And membershipStatus in the UpdateHikerMembershipStatusDto is SUSPENDED
    When the application command updateHikerMembershipStatus is invoked with that actor and UpdateHikerMembershipStatusDto
    Then the administration command returns false
    And the target hiker's membershipStatus remains ACTIVE
    And all existing sign-ups are unchanged

  Scenario: Reject an organizer without administrator authority
    Given trusted authenticated actor subject "organizer-bea" resolves to organizer "Bea" without administrator authority
    And membershipStatus in the UpdateHikerMembershipStatusDto is EXPIRED
    When the application command updateHikerMembershipStatus is invoked with that actor and UpdateHikerMembershipStatusDto
    Then the administration command returns false
    And all hiker records and sign-ups are unchanged

  Scenario: Reject a nonexistent target
    Given the target hiker does not exist
    And membershipStatus in the UpdateHikerMembershipStatusDto is SUSPENDED
    When the application command updateHikerMembershipStatus is invoked with that actor and UpdateHikerMembershipStatusDto
    Then the administration command returns false
    And no hiker is created and all existing records are unchanged

  Scenario: Reject an actor whose authenticated session is no longer valid
    Given the administrator's authenticated session has expired
    When the application command updateHikerMembershipStatus is invoked with that actor and UpdateHikerMembershipStatusDto
    Then the administration command returns false
    And no hiker or sign-up records change, no event is emitted and no notification is attempted

