Feature: updateHikerPersonalInformation updates the authenticated hiker's own profile

  Background:
    Given trusted authenticated actor subject "hiker-alex" resolves to hiker "Alex"
    And Alex's email is "alex@example.com" and birth date is "2000-10-10"
    And Alex has ACTIVE membership, no leader certification and no organizer level
    And the UpdateHikerPersonalInformationDto contains:
      | names                 | Alexandra Chen               |
      | phone                 | 613-555-0199                 |
      | homeAddress           | 20 Elgin Street, Ottawa      |
      | emergencyContactName  | Pat Chen                     |
      | emergencyContactPhone | 613-555-0198                 |
      | skillLevel            | INTERMEDIATE                 |

  Scenario: Update editable fields and skill level
    When the application command updateHikerPersonalInformation is invoked with that actor and UpdateHikerPersonalInformationDto
    Then the command returns true
    And Alex's names, phone, address, emergency contact and skill equal the DTO fields
    And Alex's email remains "alex@example.com" and birth date remains "2000-10-10"
    And Alex's membership, certification and organizer level are unchanged
    And Alex's password and recorded waiver acceptance are unchanged

  Scenario Outline: Membership does not add an update restriction
    Given Alex has <status> membership
    When the application command updateHikerPersonalInformation is invoked with that actor and UpdateHikerPersonalInformationDto
    Then the command returns true
    And Alex's editable profile fields equal the DTO fields
    And Alex's membership remains <status>
    And all existing sign-ups remain unchanged

    Examples:
      | status    |
      | EXPIRED   |
      | SUSPENDED |

  Scenario: Resolve the target from the authenticated actor
    Given trusted authenticated actor subject "hiker-bea" resolves to hiker "Bea"
    When the application command updateHikerPersonalInformation is invoked with that actor and UpdateHikerPersonalInformationDto
    Then the command returns true
    And Bea's editable profile fields equal the DTO fields
    And Alex's profile is unchanged

  Scenario: Reject an actor with no hiker account
    Given trusted authenticated actor subject "admin-morgan" resolves to an administrator with no hiker account
    When the application command updateHikerPersonalInformation is invoked with that actor and UpdateHikerPersonalInformationDto
    Then the command returns false
    And all hiker profiles are unchanged

  Scenario: Reject an actor whose authenticated session is no longer valid
    Given the trusted actor's authenticated session has expired
    When the application command updateHikerPersonalInformation is invoked with that actor and UpdateHikerPersonalInformationDto
    Then the command returns false
    And no domain records change and no notification is attempted

