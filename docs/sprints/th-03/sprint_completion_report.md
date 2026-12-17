# TH-03 Sprint Completion Report — Projects Domain & Team-Scoped Data Isolation

## 1. Delivered Capabilities

TH-03 establishes Projects as a first-class domain entity with strict team-scoped data isolation across domain, application, persistence, and presentation layers:

### Domain Model & Identity (`com.teamhub.domain`)
* Strongly-typed identifiers: `ProjectId` (`@JvmInline value class`).
* Self-validating Value Objects: `ProjectName` (trimmed, 1–50 characters) and `ProjectDescription` (trimmed, 0–500 characters, nullable).
* `ProjectStatus` lifecycle enum (`ACTIVE`, `ARCHIVED`).
* `Project` aggregate with immutable lifecycle methods (`renamed`, `archived`, `restored`).

### Schema v3 Migration & Foreign Key Enforcement (`com.teamhub.db`)
* Schema migration `2.sqm` creates `project_record` with foreign key constraint:
  `FOREIGN KEY (team_id) REFERENCES team_record(id) ON DELETE RESTRICT`.
* Compound index `project_record_team_status_created` on `(team_id, status, created_at_epoch_millis DESC)`.
* Explicit SQLite Foreign Key enforcement on both Windows Desktop (`JdbcSqliteDriver` with `foreign_keys=on`) and Android (`AndroidSqliteDriver.Callback`).

### Application Use Cases & Authoritative Team Context (`com.teamhub.application`)
* **No caller-supplied `TeamId` parameter:** All use cases resolve the active team strictly from `SessionRepository.getSession()` and verify team validity via `TeamRepository.getTeamById(activeTeamId)`.
* `CreateProjectUseCase`: Validates inputs, creates `Project`, persists via repository.
* `ListProjectsUseCase`: Lists active or archived projects strictly scoped to the active team.
* `GetProjectByIdUseCase`: Queries by `(id, activeTeamId)`; returns uniform `NotFound` for cross-team or non-existent projects to prevent metadata leakage.
* `UpdateProjectUseCase`: Modifies project details while preserving immutable ID, team ID, and creation timestamp.
* `ArchiveProjectUseCase` & `RestoreProjectUseCase`: Manages project lifecycle transitions.

### Presentation & Nested Workspace Navigation (`com.teamhub.presentation`)
* `WorkspaceRoute` sealed interface (`Home`, `Landing`, `ProjectDirectory`, `ProjectOverview`, `ProjectEdit`) manages project views inside `TeamHubState.Workspace` without mutating global top-level navigation.
* Composables: `CreateProjectDialog`, `ProjectDirectoryView` (with active/archived tabs), `ProjectOverviewView`, `ProjectEditScreen`.
* Adaptive mobile and desktop layouts with responsive `FlowRow` headers and back navigation.

## 2. Files Changed & Added

### Domain & Ports
* `composeApp/src/commonMain/kotlin/com/teamhub/domain/ProjectId.kt` *(New)*
* `composeApp/src/commonMain/kotlin/com/teamhub/domain/ProjectName.kt` *(New)*
* `composeApp/src/commonMain/kotlin/com/teamhub/domain/ProjectDescription.kt` *(New)*
* `composeApp/src/commonMain/kotlin/com/teamhub/domain/ProjectStatus.kt` *(New)*
* `composeApp/src/commonMain/kotlin/com/teamhub/domain/Project.kt` *(New)*
* `composeApp/src/commonMain/kotlin/com/teamhub/ports/ProjectRepository.kt` *(New)*
* `composeApp/src/commonMain/kotlin/com/teamhub/ports/IdGenerator.kt` *(Added `newProjectId()`)*

### Adapters & Persistence
* `composeApp/src/commonMain/sqldelight/com/teamhub/db/2.sqm` *(New Migration v3)*
* `composeApp/src/commonMain/sqldelight/com/teamhub/db/TeamHubDatabase.sq` *(Appended project queries)*
* `composeApp/src/commonMain/kotlin/com/teamhub/adapters/persistence/SqlDelightProjectRepository.kt` *(New)*
* `composeApp/src/desktopMain/kotlin/com/teamhub/adapters/persistence/DesktopDatabaseDriverFactory.kt` *(FK enabled)*
* `composeApp/src/androidMain/kotlin/com/teamhub/adapters/persistence/AndroidDatabaseDriverFactory.kt` *(FK enabled)*
* `composeApp/src/commonMain/kotlin/com/teamhub/adapters/system/UuidIdGenerator.kt` *(Implemented `newProjectId`)*

### Application Use Cases
* `composeApp/src/commonMain/kotlin/com/teamhub/application/CreateProjectUseCase.kt` *(New)*
* `composeApp/src/commonMain/kotlin/com/teamhub/application/ListProjectsUseCase.kt` *(New)*
* `composeApp/src/commonMain/kotlin/com/teamhub/application/GetProjectByIdUseCase.kt` *(New)*
* `composeApp/src/commonMain/kotlin/com/teamhub/application/UpdateProjectUseCase.kt` *(New)*
* `composeApp/src/commonMain/kotlin/com/teamhub/application/ArchiveProjectUseCase.kt` *(New)*
* `composeApp/src/commonMain/kotlin/com/teamhub/application/RestoreProjectUseCase.kt` *(New)*

### Presentation Layer
* `composeApp/src/commonMain/kotlin/com/teamhub/presentation/WorkspaceRoute.kt` *(New)*
* `composeApp/src/commonMain/kotlin/com/teamhub/presentation/TeamHubState.kt` *(Extended Workspace state)*
* `composeApp/src/commonMain/kotlin/com/teamhub/presentation/TeamHubViewModel.kt` *(Wired 6 use cases & state handlers)*
* `composeApp/src/commonMain/kotlin/com/teamhub/presentation/screens/CreateProjectDialog.kt` *(New)*
* `composeApp/src/commonMain/kotlin/com/teamhub/presentation/screens/ProjectDirectoryView.kt` *(New)*
* `composeApp/src/commonMain/kotlin/com/teamhub/presentation/screens/ProjectOverviewView.kt` *(New)*
* `composeApp/src/commonMain/kotlin/com/teamhub/presentation/screens/ProjectEditScreen.kt` *(New)*
* `composeApp/src/commonMain/kotlin/com/teamhub/presentation/screens/TeamWorkspaceScreen.kt` *(Updated routing & responsive UI)*
* `composeApp/src/commonMain/kotlin/com/teamhub/App.kt` *(Updated parameters)*
* `composeApp/src/desktopMain/kotlin/com/teamhub/Main.kt` *(Wired DI)*
* `composeApp/src/androidMain/kotlin/com/teamhub/MainActivity.kt` *(Wired DI)*

### Tests
* `composeApp/src/commonTest/kotlin/com/teamhub/domain/ProjectTest.kt` *(New)*
* `composeApp/src/commonTest/kotlin/com/teamhub/testing/Fakes.kt` *(Updated with `FakeProjectRepository`)*
* `composeApp/src/desktopTest/kotlin/com/teamhub/adapters/persistence/SqlDelightProjectRepositoryTest.kt` *(New)*
* `composeApp/src/desktopTest/kotlin/com/teamhub/adapters/persistence/DatabaseMigrationV2ToV3Test.kt` *(New)*
* `composeApp/src/commonTest/kotlin/com/teamhub/application/CreateProjectUseCaseTest.kt` *(New)*
* `composeApp/src/commonTest/kotlin/com/teamhub/application/ListProjectsUseCaseTest.kt` *(New)*
* `composeApp/src/commonTest/kotlin/com/teamhub/application/GetProjectByIdUseCaseTest.kt` *(New)*
* `composeApp/src/commonTest/kotlin/com/teamhub/application/UpdateProjectUseCaseTest.kt` *(New)*
* `composeApp/src/commonTest/kotlin/com/teamhub/application/ArchiveProjectUseCaseTest.kt` *(New)*
* `composeApp/src/commonTest/kotlin/com/teamhub/application/RestoreProjectUseCaseTest.kt` *(New)*
* `composeApp/src/commonTest/kotlin/com/teamhub/presentation/TeamHubViewModelTest.kt` *(Updated)*

## 3. Test Coverage & Quality Metrics

* **Baseline Test Count (TH-02.5):** 111 tests
* **New Automated Tests (TH-03):** 18 tests
* **Total Test Count:** 129 tests
* **Test Pass Rate:** 100% (129/129 passed)
* **Regressions Detected:** 