# Engineering Debrief: TH-02.5 — Multi-Team Workspace Foundation

**To:** Senior Developer / Project Owner  
**From:** Implementation Engineer  
**Milestone:** TH-02.5 (`feat/th-02.5-multi-team-workspace`)  
**Baseline Verified:** `v-TH-0.2` (`eeb324c`) — 91 tests passing  
**Post-Implementation Status:** 111 tests passing (0 failures, 0 skipped), Desktop & Android builds green  

---

## 1. Initial Reconnaissance & Architectural Checkpoint Findings

Before touching production code, I inspected the five file groups specified in the brief. Here is the exact baseline state we found and how it shaped the implementation:

1. **Database Schema (`TeamHubDatabase.sq` & `1.sqm`):**
   - `team_record` was already defined in v1 as:
     ```sql
     CREATE TABLE team_record (
         id TEXT NOT NULL PRIMARY KEY,
         name TEXT NOT NULL,
         description TEXT,
         created_at_epoch_millis INTEGER NOT NULL
     );
     ```
   - There was **no** single-row `CHECK` constraint or singleton primary key on `team_record` (unlike `session_record`, which hardcodes `WHERE id = 'current_session'`).
   - The single-team limitation was strictly caused by `selectCurrentTeam` using `ORDER BY created_at_epoch_millis DESC LIMIT 1` and `TeamRepository` only exposing `getTeam(): Team?`.
   - **Decision:** Zero schema migration (`2.sqm`) required. Keeping schema v2 intact avoided any migration risk against existing TH-01/TH-02 SQLite files while supporting multiple rows out of the box.

2. **Session & Draft Infrastructure (`SessionState`, `DraftRepository`):**
   - `SessionState` already carried `activeTeamId: TeamId?` and a domain helper `withActiveTeam(teamId: TeamId, nowEpochMillis: Long)` that updates `activeTeamId` and sets `lastDestination = NavigationDestination.WORKSPACE` while preserving `screenContextJson`.
   - `SaveSessionUseCase` was constructing a new `SessionState` from scratch on every call, whereas active-team switching needed to read the existing session first so `screenContextJson` is never wiped.
   - `DraftType.TEAM_CREATION` drafts are looked up via `getLatestByType(DraftType.TEAM_CREATION)` and do not mutate `SessionState.activeTeamId` until `submitCreateTeam()` succeeds.

---

## 2. What Was Implemented & How

### 2.1 Domain & Ports Layer
- **`NavigationDestination.kt`:**
  - Added `TEAM_SELECTION` to the enum (`WELCOME`, `CREATE_TEAM`, `TEAM_SELECTION`, `WORKSPACE`).
- **`TeamRepository.kt`:**
  - Extended the persistence port with explicit multi-team operations:
    - `suspend fun getAllTeams(): List<Team>` (deterministic creation-time order)
    - `suspend fun getTeamById(id: TeamId): Team?`
    - `suspend fun updateTeam(team: Team)`
  - Retained `suspend fun getTeam(): Team?` for backward compatibility with `GetCurrentTeamUseCase` and `CompareDraftUseCase`.

### 2.2 Persistence Layer (`TeamHubDatabase.sq` & `SqlDelightTeamRepository.kt`)
- **SQLDelight Queries Added (`TeamHubDatabase.sq`):**
  - `selectAllTeams`: `SELECT id, name, description, created_at_epoch_millis FROM team_record ORDER BY created_at_epoch_millis ASC;`
  - `selectTeamById`: `SELECT id, name, description, created_at_epoch_millis FROM team_record WHERE id = ?;`
  - `updateTeam`: `UPDATE team_record SET name = ?, description = ? WHERE id = ?;` (intentionally excludes `created_at_epoch_millis` so creation timestamp is immutable at the SQL level).
- **Adapter Implementation (`SqlDelightTeamRepository.kt`):**
  - Implemented `getAllTeams()`, `getTeamById(id)`, and `updateTeam(team)` on `ioDispatcher`.
  - All SQLite/driver failures are caught and wrapped in `TeamPersistenceException` so no SQLDelight types or raw SQL exceptions leak across the port boundary.

### 2.3 Application Layer (Use Cases)
- **`ListTeamsUseCase.kt` (MS-02):**
  - Calls `teamRepository.getAllTeams()` and returns `ListTeamsResult.Success(teams)` or `ListTeamsResult.PersistenceError(cause)`.
- **`GetTeamByIdUseCase.kt` (MS-03):**
  - Calls `teamRepository.getTeamById(id)` and maps to `GetTeamByIdResult.Found(team)`, `NotFound`, or `PersistenceError(cause)`.
- **`UpdateTeamUseCase.kt` (MS-07):**
  - Validates `rawName` via `TeamName.from(rawName)` (returns `UpdateTeamResult.ValidationError(TeamValidationError.BLANK_TEAM_NAME)` if blank) and normalizes `rawDescription` via `TeamDescription.fromNullable(rawDescription)`.
  - Fetches the existing record via `teamRepository.getTeamById(id)` (returning `UpdateTeamResult.NotFound` if missing).
  - Copies the existing `Team` with only `name` and `description` modified—guaranteeing `id` and `createdAtEpochMillis` are preserved—and persists via `teamRepository.updateTeam(updatedTeam)`.
- **`SwitchActiveTeamUseCase.kt` (MS-05):**
  - Verifies the target `TeamId` exists via `teamRepository.getTeamById(teamId)`. If null, returns `SwitchActiveTeamResult.TeamNotFound` without touching the session.
  - Reads the existing `SessionState` from `sessionRepository.getSession()`.
  - If an existing session is present, calls `existingSession.withActiveTeam(teamId, timeProvider.nowEpochMillis())`, which preserves `screenContextJson`. If no session exists yet, initializes a clean `WORKSPACE` session for that `teamId`.
  - Saves and returns `SwitchActiveTeamResult.Success(targetTeam, updatedSession)`.
- **`RestoreSessionUseCase.kt` (MS-01 / MS-08):**
  - Replaced the single-team `teamRepository.getTeam()` lookup with `teamRepository.getAllTeams()`.
  - Resolves `activeTeam` by matching `savedSession.activeTeamId` against `allTeams`.
  - **Startup routing rules implemented:**
    - No saved session + no teams $\rightarrow$ `FirstLaunch` (`WelcomeScreen`).
    - No saved session + teams exist $\rightarrow$ `Restored(WORKSPACE, allTeams.last())`.
    - Saved session `WORKSPACE` + valid `activeTeam` $\rightarrow$ `Restored(WORKSPACE, activeTeam, screenContextJson)`.
    - Saved session `WORKSPACE` + missing/invalid `activeTeamId` + teams exist $\rightarrow$ `Fallback(TEAM_SELECTION, null, reason)` (never silently assumes the first row is active when a specific saved team ID is invalid).
    - Saved session `WORKSPACE` + zero teams in DB $\rightarrow$ `Fallback(WELCOME, null, reason)`.
    - Saved session `TEAM_SELECTION` $\rightarrow$ `Restored(TEAM_SELECTION, activeTeam)` (or `WELCOME` if DB is empty).
    - Saved session `CREATE_TEAM` $\rightarrow$ `Restored(CREATE_TEAM, activeTeam ?: allTeams.lastOrNull())`, preserving cold-start draft recovery.

### 2.4 Presentation Layer & Platform Wiring
- **`TeamHubState.kt`:**
  - Added `TeamHubState.TeamSelection` holding `teams: List<Team>`, `activeTeamId: TeamId?`, and edit-dialog state fields.
  - Extended `TeamHubState.Workspace` with `availableTeams: List<Team>` and edit-dialog state fields.
- **`TeamHubViewModel.kt`:**
  - Added `openTeamSelection()`, `selectTeam(teamId: TeamId)`, `startEditingTeam(team: Team)`, `onEditNameChanged()`, `onEditDescriptionChanged()`, `submitEditTeam()`, and `dismissEditTeam()`.
  - Updated `cancelCreateTeam()`: flushes autosave, checks if teams exist via `listTeamsUseCase`, and routes to `TEAM_SELECTION` if teams exist (or `WELCOME` if zero teams exist).
- **UI Screens (`TeamSelectionScreen.kt`, `TeamWorkspaceScreen.kt`, `EditTeamDialog.kt`, `App.kt`):**
  - `TeamSelectionScreen`: Lists all persisted teams with an `ACTIVE` badge on the current team, `Edit` and `Open/Select` buttons per card, a top-right `Create Team` button, and an empty-state fallback.
  - `TeamWorkspaceScreen`: Kept the TH-01/TH-02 workspace layout intact and introduced a top-bar team switcher (`OutlinedButton` + `DropdownMenu`) showing other teams for one-click switching, `All Teams (N)` to open the picker, `+ Create Another Team`, and an `Edit Team` button in the header.
  - `EditTeamDialog`: Shared Material 3 dialog used from both the picker and the workspace to edit team name and description with domain validation feedback.
- **Entry Points (`Main.kt` & `MainActivity.kt`):**
  - Wired `ListTeamsUseCase`, `GetTeamByIdUseCase`, `UpdateTeamUseCase`, and `SwitchActiveTeamUseCase` into `TeamHubViewModel` on both Windows Desktop and Android.

---

## 3. Problems Encountered & How We Mitigated Them

### Problem 1: Exhaustive `when` Breakage After Introducing `NavigationDestination.TEAM_SELECTION`
- **What Happened:** Adding `TEAM_SELECTION` to `NavigationDestination` in Block 6 immediately broke `compileKotlinDesktop` at `RestoreSessionUseCase.kt:44` and `TeamHubViewModel.kt:94` because Kotlin enforces exhaustive `when` branches on sealed types and enums.
- **Mitigation:** Rather than adding a catch-all `else` branch (which hides unhandled navigation states in future sprints), we explicitly wired the ` NavigationDestination.TEAM_SELECTION` branch in both `RestoreSessionUseCase` and `TeamHubViewModel`.

### Problem 2: Regression Risk in Legacy `RestoreSessionUseCaseTest` Fallback Behaviour
- **What Happened:** My first pass at updating `RestoreSessionUseCase` returned `FirstLaunch` whenever `allTeams.isEmpty()` before checking `savedSession`. However, an existing TH-02 test (`fallsBackToWelcomeWhenSessionPointsToWorkspaceWithNoTeam`) specifically tested the scenario where a saved session pointed to `WORKSPACE` for a deleted team when no teams remained in the DB, expecting `RestoreSessionResult.Fallback(NavigationDestination.WELCOME, null, reason)` rather than `FirstLaunch`.
- **Mitigation:** Inspected `RestoreSessionUseCaseTest.kt` before running the test suite and refined `RestoreSessionUseCase.kt` (Block 13) so `savedSession == null` is checked first, and when `savedSession.lastDestination == WORKSPACE`, it branches into:
  - `activeTeam != null` $\rightarrow$ `Restored(WORKSPACE, activeTeam)`
  - `allTeams.isNotEmpty()` $\rightarrow$ `Fallback(TEAM_SELECTION, ...)`
  - `else` (no teams exist) $\rightarrow$ `Fallback(WELCOME, ...)`
  This preserved 100% compatibility with TH-02 session tests while adding the multi-team fallback to `TEAM_SELECTION`.

### Problem 3: Regex Replacement Corruption in `Fakes.kt` & Unupdated Test Constructor in `TeamHubViewModelTest.kt`
- **What Happened:** In Block 6, using a multiline regex `-replace` on `Fakes.kt` left a trailing brace/fragment syntax error at line 52, and `TeamHubViewModelTest.kt` failed test compilation because its `createViewModel()` helper wasn't passing the four new use cases (`listTeamsUseCase`, `getTeamByIdUseCase`, `updateTeamUseCase`, `switchActiveTeamUseCase`).
- **Mitigation:** Replaced the brittle regex patch with a clean, full-file write of `Fakes.kt` and updated `TeamHubViewModelTest.kt` to instantiate and pass all four new use cases against the shared `FakeTeamRepository` and `FakeSessionRepository`.

### Problem 4: Gradle `--tests` Filter Rejected by Lifecycle `:composeApp:test` Task
- **What Happened:** Running `.\gradlew test --tests "com.teamhub.application.RestoreSessionUseCaseTest"` failed with `Unknown command-line option '--tests'` because in Kotlin Multiplatform, `test` is an aggregate lifecycle task rather than a `Test` task type.
- **Mitigation:** Switched targeted test execution to the concrete JVM/Desktop test task (`.\gradlew desktopTest --tests "..."`), which supports standard JUnit test filtering and runs in ~30–35s.

---

## 4. Verification Summary

- **Baseline Test Count (TH-02):** 91 tests
- **New Tests Added (TH-02.5):** 20 tests
  - `ListTeamsUseCaseTest` (3 tests)
  - `GetTeamByIdUseCaseTest` (3 tests)
  - `UpdateTeamUseCaseTest` (4 tests)
  - `SwitchActiveTeamUseCaseTest` (3 tests)
  - `RestoreSessionUseCaseTest` (+2 multi-team tests)
  - `TeamHubViewModelTest` (+3 multi-team navigation, switching, and editing tests)
  - `SqlDelightTeamRepositoryTest` (+2 multi-team persistence & data isolation tests, plus expanded exception checks)
- **Final Automated Test Count:** **111 tests run, 111 passed, 0 failures, 0 skipped** (`.\gradlew desktopTest --no-daemon`)
- **Android Build Verification:** `.\gradlew assembleDebug --no-daemon` — **BUILD SUCCESSFUL**

---

## 5. Next Step: Final Atomic Git Commits

Right now, Commit 1 (`docs(th-02.5): add microsprint specification and assessment`) is committed on `feat/th-02.5-multi-team-workspace`, and all code, test, and documentation files are sitting cleanly in the working tree ready to be committed in the focused sequence from Section 10.3 of your brief.

Say the word and we will run the final PowerShell block to create the focused commits (`refactor(domain)`, `feat(application)`, `feat(persistence)`, `feat(presentation)`, `test(th-02.5)`, `docs(th-02.5)`) and verify `git log` and `git status`.