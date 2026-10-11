Feature: registerHiker creates a hiker using an issued invitation

Background:
    Given the application clock is "2026-10-10T12:00:00-04:00" in "America/Toronto"
    And invitation code "CAIRN-101" exists and is unused
    And no hiker has email "alex@example.com"
    And the RegisterHikerDto contains:
      | invitationCode        | CAIRN-101                     |
      | names                 | Alex Chen                     |
      | email                 | alex@example.com              |
      | password              | example-password              |
      | phone                 | 613-555-0101                  |
      | homeAddress           | 10 Bank Street, Ottawa        |
      | dateOfBirth           | 2000-10-10                    |
      | emergencyContactName  | Sam Chen                      |
      | emergencyContactPhone | 613-555-0102                  |
      | skillLevel            | BEGINNER                      |
      | waiverAccepted        | true                          |
      | guardianName          | null                          |
      | guardianWaiverAccepted | null                          |

  Scenario: Register an adult
    When the application command registerHiker is invoked with that RegisterHikerDto
    Then a new hiker is created with a returned UUID
    And the hiker's names, email, phone, home address, birth date, emergency contact and skill level equal the DTO fields
    And the hiker's membershipStatus is ACTIVE
    And the password is stored as a hash rather than the supplied plaintext
    And the hiker's waiver acceptance is recorded at "2026-10-10T12:00:00-04:00"
    And invitation code "CAIRN-101" is marked used
    And the hiker can authenticate using the supplied credentials

  Scenario: A hiker exactly 18 needs no guardian consent
    Given dateOfBirth in the RegisterHikerDto is "2008-10-10"
    When the application command registerHiker is invoked with that RegisterHikerDto
    Then a new adult hiker is created with ACTIVE membership
    And the waiver acceptance time is recorded
    And invitation code "CAIRN-101" is marked used

  Scenario: Register a minor with guardian consent
    Given dateOfBirth in the RegisterHikerDto is "2008-10-11"
    And guardianName in the RegisterHikerDto is "Sam Chen"
    And guardianWaiverAccepted in the RegisterHikerDto is true
    When the application command registerHiker is invoked with that RegisterHikerDto
    Then a new minor hiker is created with ACTIVE membership
    And guardian name "Sam Chen" and guardian waiver acceptance are recorded for that hiker
    And hiker and guardian waiver acceptance times are "2026-10-10T12:00:00-04:00"
    And invitation code "CAIRN-101" is marked used

  Scenario Outline: Reject a minor without complete guardian consent
    Given dateOfBirth in the RegisterHikerDto is "2008-10-11"
    And guardianName in the RegisterHikerDto is <name>
    And guardianWaiverAccepted in the RegisterHikerDto is <accepted>
    When the application command registerHiker is invoked with that RegisterHikerDto
    Then registration is rejected with a null result
    And no hiker or waiver record is created
    And invitation code "CAIRN-101" remains unused

    Examples:
      | name       | accepted |
      | null       | true     |
      | "Sam Chen" | false    |
      | "Sam Chen" | null     |

  Scenario Outline: Reject an unknown or used invitation
    Given invitationCode in the RegisterHikerDto is "<code>"
    And invitation code "<code>" is <state>
    When the application command registerHiker is invoked with that RegisterHikerDto
    Then registration is rejected with a null result
    And no hiker or waiver record is created
    And invitation code state is unchanged

    Examples:
      | code      | state   |
      | UNKNOWN   | absent  |
      | CAIRN-102 | used    |

  Scenario: Reject duplicate email
    Given a hiker already exists with email "alex@example.com"
    When the application command registerHiker is invoked with that RegisterHikerDto
    Then registration is rejected with a null result
    And no additional hiker or waiver record is created
    And invitation code "CAIRN-101" remains unused

  Scenario Outline: Reject a missing mandatory text field
    Given the <field> field in the RegisterHikerDto is empty
    When the application command registerHiker is invoked with that RegisterHikerDto
    Then registration is rejected with a null result
    And no hiker or waiver record is created
    And invitation code "CAIRN-101" remains unused

    Examples:
      | field                 |
      | names                 |
      | email                 |
      | password              |
      | phone                 |
      | homeAddress           |
      | emergencyContactName  |
      | emergencyContactPhone |

  Scenario: Reject missing waiver acceptance
    Given waiverAccepted in the RegisterHikerDto is false
    When the application command registerHiker is invoked with that RegisterHikerDto
    Then registration is rejected with a null result
    And no hiker or waiver record is created
    And invitation code "CAIRN-101" remains unused

