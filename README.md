# SEG 3102 CAR-HMS project: Group 08

## Project overview
This repository holds the group's work on the Cairn Hiking Event Management System (CAR-HMS), which helps the Cairn Hiking Club manage hikes, hiker registrations, waitlists and notifications.

For more information about the CAR-HMS, please consult the initial requirements document (CAR-Req-01).

## Development setup

For Deliverable 1, the project includes Kotlin interfaces, DTOs and initial Cucumber `.feature` contracts. Step definitions and command implementations are not implemented yet.

To check compilation in Windows PowerShell:

```powershell
.\gradlew.bat compileKotlin compileTestKotlin
```

For now, `./gradlew build` runs Cucumber scenarios and fails with `UndefinedStepException` because step definitions are missing. Compilation checks do not verify contract behavior.

## Project structure

- `src/main` holds the application code.
- `src/test` holds the tests and the use-case contracts.
- `docs` holds the deliverable reports.

## Deliverables

- [Deliverable 1 - Requirement Analysis](docs/deliverable-1.md)

## Team members

| Name | GitHub username |
|---|---|
| Sonja Jovic | sonja-jovic |
| Lina EL Yacoubi | LinaElYacoubi |
| Alae Kabir | AlaeKabir |
| Ipinoluwa Hezekiah Shobayo | ipy06 |
| Joshua Fong Suk Koon | YongEn0324 |
