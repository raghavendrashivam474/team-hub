# TH-01 Implementation Plan

- **Sprint:** TH-01 — First Manifestation
- **Branch:** `feat/th-01-first-manifestation`

---

## 1. Work Breakdown & Implementation Sequence

| Phase | Workstream | Description | Status |
|---|---|---|---|
| **Phase 0** | Repository Inspection & Safety | Verify `main` at `fbd77f8` (`v0.0`), audit S0 files, inspect JDK 21 & Android SDK, establish feature branch and sprint specification. | COMPLETED |
| **Phase 1** | Cross-Platform Build Foundation | Bootstrap Gradle 8.11.1 wrapper, `libs.versions.toml`, root and `:composeApp` build scripts for Windows Desktop and Android. | COMPLETED |
| **Phase 2** | Architecture Foundation | Implement pure Kotlin `Team` domain entity, value objects, validation rules, `TeamRepository` port, `CreateTeamUseCase`, `GetCurrentTeamUseCase`, and unit tests. | COMPLETED |
| **Phase 3** | Local Persistence | Define `TeamHubDatabase.sq`, implement `SqlDelightTeamRepository`, platform `DatabaseDriverFactory` (Windows JDBC SQLite + Android SQLite), and persistence integration tests. | COMPLETED |
| **Phase 4** | Team Creation | Implement `WelcomeScreen`, `CreateTeamScreen`, validation feedback, and application state orchestration. | COMPLETED |
| **Phase 5** | Team Workspace | Implement `TeamWorkspaceScreen` displaying team identity, description, metadata, and clearly marked future domain placeholders. | COMPLETED |
| **Phase 6** | Cross-Platform Verification | Execute unit/persistence tests, build Android Debug APK, verify Windows Desktop and Android launch + restart persistence. | COMPLETED |
| **Phase 7** | Sprint Documentation & Review | Complete `architecture_notes.md`, `verification_report.md`, `sprint_completion_report.md`, and `post_completion_report.md`. | COMPLETED |

## 2. Architectural Boundaries
- `com.teamhub.domain`: Pure Kotlin domain logic (`Team`, `TeamId`, validation). Zero external dependencies.
- `com.teamhub.ports`: Repository and infrastructure interfaces (`TeamRepository`).
- `com.teamhub.application`: Use cases (`CreateTeamUseCase`, `GetCurrentTeamUseCase`). Depends only on `domain` and `ports`.
- `com.teamhub.adapters.persistence`: SQLDelight implementation (`SqlDelightTeamRepository`, `DatabaseDriverFactory`).
- `com.teamhub.presentation`: Compose Multiplatform UI and state holder (`TeamHubViewModel`, screens). Depends on `application` and `domain`.
