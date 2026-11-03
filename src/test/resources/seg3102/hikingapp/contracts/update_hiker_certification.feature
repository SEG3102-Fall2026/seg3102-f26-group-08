Feature: updateHikerCertification records certification and organizer level

  Background:
    Given administrator "Morgan" is authenticated with actor subject "admin-morgan"
    And hiker "30000000-0000-0000-0000-000000000001" exists with ACTIVE membership and BEGINNER skill
    And that hiker has no leader certification and no organizer level
    And the UpdateHikerCertificationDto contains:
      | hikerId           | 30000000-0000-0000-0000-000000000001 |
      | certificateNumber | NCC-LEADER-42                        |
      | issueDate         | 2026-10-01                           |
      | expiryDate        | 2027-10-01                           |
      | organizerLevel    | ADVANCED                             |

  Scenario: Record certification and make a hiker an organizer
    When the application command updateHikerCertification is invoked with that actor and UpdateHikerCertificationDto
    Then the administration command returns true
    And a leader certification with number "NCC-LEADER-42", issue date "2026-10-01" and expiry date "2027-10-01" is recorded
    And that certification is associated with the target hiker
    And the target hiker's organizer level becomes ADVANCED
    And the target hiker is an organizer
    And the target hiker's membership remains ACTIVE and skill remains BEGINNER
    And all personal information and existing sign-ups are unchanged

  Scenario: Update an existing organizer's certification and level
    Given the target hiker has certificate "OLD-17" and INTERMEDIATE organizer level
    When the application command updateHikerCertification is invoked with that actor and UpdateHikerCertificationDto
    Then the administration command returns true
    And the target hiker's recorded certification fields equal the DTO fields
    And the target hiker's organizer level becomes ADVANCED
    And the target hiker's membership and skill remain unchanged

  Scenario Outline: Use the same four-level vocabulary for organizer level
    Given organizerLevel in the UpdateHikerCertificationDto is <level>
    When the application command updateHikerCertification is invoked with that actor and UpdateHikerCertificationDto
    Then the administration command returns true
    And the target hiker's organizer level becomes <level>
    And the recorded certification equals the DTO's certificateNumber, issueDate and expiryDate
    And the target hiker's skill remains BEGINNER

    Examples:
      | level        |
      | BEGINNER     |
      | INTERMEDIATE |
      | ADVANCED     |
      | EXPERT       |

  Scenario: Reject a hiker recording their own certification
    Given trusted authenticated actor subject "hiker-alex" resolves to the target hiker without administrator authority
    When the application command updateHikerCertification is invoked with that actor and UpdateHikerCertificationDto
    Then the administration command returns false
    And no certification is recorded and no organizer level is assigned
    And the target hiker's records are unchanged

  Scenario: Reject an organizer without administrator authority
    Given trusted authenticated actor subject "organizer-bea" resolves to organizer "Bea" without administrator authority
    When the application command updateHikerCertification is invoked with that actor and UpdateHikerCertificationDto
    Then the administration command returns false
    And all hiker records are unchanged

  Scenario: Reject a nonexistent target
    Given the target hiker does not exist
    When the application command updateHikerCertification is invoked with that actor and UpdateHikerCertificationDto
    Then the administration command returns false
    And no hiker, certification or organizer association is created

  Scenario: Reject an actor whose authenticated session is no longer valid
    Given the administrator's authenticated session has expired
    When the application command updateHikerCertification is invoked with that actor and UpdateHikerCertificationDto
    Then the administration command returns false
    And no hiker or sign-up records change, no event is emitted and no notification is attempted

