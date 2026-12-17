# Post-Implementation Engineering Debrief: Milestone TH-03 — Projects Domain & Team-Scoped Data Isolation

**To:** Senior Engineering Team / Architectural Review  
**From:** Core Engineering  
**Branch:** `feat/th-03-projects-domain`  
**Baseline:** `v-TH-0.2.5` (`cd0db3f`)  
**Status:** Complete — 129/129 Tests Passing — Desktop & Android Verified  

---

## 1. Executive Summary & Objective

Milestone **TH-03** introduces the **Projects domain** as a first-class citizen in Team Hub. While previous milestones (TH-01 through TH-02.5) established multi-team identity, workspace switching, draft recovery, and session persistence, the platform lacked any domain entities *scoped inside* an individual team's workspace.

The core objective was to establish full project lifecycle management—creation, listing, point retrieval, editing, archiving, and restoration—under an uncompromised **team-scoped data isolation model**. Every project must belong to exactly one team, cross-team access must be structurally impossible at both the persistence and application layers, and referential integrity must be strictly enforced across both Windows Desktop and Android Mobile without regressing existing data.

---

## 2. What Was Implemented

### 2.1 Domain Layer (`composeApp/src/commonMain/kotlin/com/teamhub/domain`)
- **`ProjectId`:** Strongly-typed identity implemented as an `@JvmInline value class` wrapping a string (formatted as `project-<uuid>`).
- **`ProjectName`:** Value object enforcing trimming and length boundaries (1 to 50 characters inclusive). Throws `IllegalArgumentException` on empty, blank, or overflowing input.
- **`ProjectDescription`:** Optional value object enforcing trimming and maximum length (500 characters inclusive). Blank strings normalize to `null`.
- **`ProjectStatus`:** Domain enum representing lifecycle states: `ACTIVE` and `ARCHIVED`.
- **`Project`:** Immutable aggregate root containing:
  - `id: ProjectId`
  - `teamId: TeamId` (owning team)
  - `name: ProjectName`
  - `description: ProjectDescription?`
  - `createdAtEpochMillis: Long`
  - `updatedAtEpochMillis: Long`
  - `status: ProjectStatus`
  - Mutation methods returning new instances with updated timestamps: `renamed(...)`, `archived(...)`, and `restored(...)`.
- **Ports (`com.teamhub.ports`):**
  - `ProjectRepository`: Interface defining team-scoped persistence contracts:
    - `createProject(project: Project)`
    - `getProjectsByTeam(teamId: TeamId, status: ProjectStatus): List<Project>`
    - `getProjectById(teamId: TeamId, projectId: ProjectId): Project?`
    - `updateProject(project: Project)`
  - `ProjectPersistenceException`: Typed domain exception for database errors and constraint violations.
  - `IdGenerator`: Extended with `newProjectId(): ProjectId`.

---

### 2.2 Persistence Layer & Schema v3 Migration (`com.teamhub.db`)
- **Schema Migration `2.sqm`:**
  Safely upgrades database schema from version 2 to version 3 by creating the `project_record` table and compound index:
  ```sql
  CREATE TABLE project_record (
      id TEXT NOT NULL PRIMARY KEY,
      team_id TEXT NOT NULL,
      name TEXT NOT NULL,
      description TEXT,
      created_at_epoch_millis INTEGER NOT NULL,
      updated_at_epoch_millis INTEGER NOT NULL,
      status TEXT NOT NULL,
      FOREIGN KEY (team_id) REFERENCES team_record(id) ON DELETE RESTRICT
  );

  CREATE INDEX project_record_team_status_created
      ON project_record(team_id, status, created_at_epoch_millis DESC);
  ```
- **Scoped SQL Queries (`TeamHubDatabase.sq`):**
  - `insertProject`: Uses standard `INSERT INTO project_record` (explicitly avoiding `INSERT OR REPLACE` so primary key collisions fail loudly).
  - `selectProjectsByTeamAndStatus`: Scoped strictly by `team_id = ? AND status = ? ORDER BY created_at_epoch_millis DESC`.
  - `selectProjectByIdAndTeam`: Point query constrained by `id = ? AND team_id = ?`.
  - `updateProject`: Updates `name`, `description`, `updated_at_epoch_millis`, and `status` WHERE `id = ? AND team_id = ?`.
- **SQLDelight Adapter (`SqlDelightProjectRepository`):**
  Maps database rows to domain models and wraps underlying SQLite exceptions into `ProjectPersistenceException`.
- **Cross-Platform Foreign Key Enforcement:**
  - **Desktop (`DesktopDatabaseDriverFactory`):** Supplies `Properties().apply { put("foreign_keys", "on") }` to `JdbcSqliteDriver`.
  - **Android (`AndroidDatabaseDriverFactory`):** Implements `AndroidSqliteDriver.Callback(TeamHubDatabase.Schema)` overriding `onConfigure` to call `db.setForeignKeyConstraintsEnabled(true)`.

---

### 2.3 Application Layer (`composeApp/src/commonMain/kotlin/com/teamhub/application`)
Six isolated use cases were implemented following the **Authoritative Active-Team Context Contract** (no use case accepts an external `TeamId` parameter; all resolve active team context strictly from `SessionRepository` and verify existence against `TeamRepository`):

1. **`CreateProjectUseCase`:** Resolves active team, validates input strings against domain rules, creates the `Project` entity via `IdGenerator` and `TimeProvider`, and persists it.
2. **`ListProjectsUseCase`:** Resolves active team and retrieves all projects matching the requested `ProjectStatus` (defaults to `ACTIVE`).
3. **`GetProjectByIdUseCase`:** Resolves active team and queries the repository by `(teamId, projectId)`. If the project belongs to another team or does not exist, returns a uniform `NotFound` result without leaking cross-team existence.
4. **`UpdateProjectUseCase`:** Resolves active team, fetches the existing project, validates updated attributes, produces an updated instance via `existing.renamed(...)`, and updates storage.
5. **`ArchiveProjectUseCase`:** Resolves active team, fetches the project, transitions state via `existing.archived(...)`, and persists.
6. **`RestoreProjectUseCase`:** Resolves active team, fetches the project, transitions state via `existing.restored(...)`, and persists.

---

### 2.4 Presentation Layer & Nested Routing (`com.teamhub.presentation`)
- **`WorkspaceRoute` Architecture:**
  Introduced a nested navigation model within `TeamHubState.Workspace` without modifying the global top-level `NavigationDestination` enum:
  - `WorkspaceRoute.Home` / `Landing`: Workspace overview and domain entry cards.
  - `WorkspaceRoute.ProjectDirectory`: Team-scoped project listing with tab filtering (`Active Projects` vs `Archived Projects`).
  - `WorkspaceRoute.ProjectOverview(projectId)`: Detailed project metadata, description, and action buttons.
  - `WorkspaceRoute.ProjectEdit(projectId)`: In-place project editing form with real-time validation.
- **State Integration (`TeamHubState.Workspace`):**
  Enriched with project collection, selected project detail, active status filter, loading indicators, dialog visibility, and form input/validation states.
- **Composables:**
  - `CreateProjectDialog`: Modal form for project creation.
  - `ProjectDirectoryView`: Responsive project grid with empty states, tab switching, and card navigation.
  - `ProjectOverviewView`: Metadata inspector with status badges, edit trigger, and archive/restore actions.
  - `ProjectEditScreen`: Form screen with inline field validation.
  - `TeamWorkspaceScreen`: Router composable hosting top-bar workspace switching and nested project screens.
- **ViewModel (`TeamHubViewModel`):**
  Wired to all six project use cases, providing reactive state updates and automatic project re-fetching on team switching.

---

## 3. How It Was Implemented: Architectural Invariants

### Invariant 1: Authoritative Active-Team Context
A major architectural risk in multi-tenant or team-scoped software is parameter injection attacks or UI desynchronization bugs, where a caller passes an arbitrary `teamId` in an API call or use case invocation.

To prevent this class of bug structurally:
- **Contract:** No project use case accepts a caller-supplied `TeamId` parameter.
- **Resolution Pipeline:**
  1. Use case reads `SessionRepository.getSession()`.
  2. If session is null or has no `activeTeamId`, the use case immediately returns `NoActiveTeam`.
  3. Use case queries `TeamRepository.getTeamById(session.activeTeamId)`.
  4. If the team does not exist in storage (e.g., corrupted state), the use case returns `ActiveTeamNotFound`.
  5. Only once verified does the use case execute the repository query using the authoritative `activeTeamId`.

### Invariant 2: Uniform 404 & Anti-Enumeration Defense
In `GetProjectByIdUseCase`, `UpdateProjectUseCase`, `ArchiveProjectUseCase`, and `RestoreProjectUseCase`, querying by both `(projectId, activeTeamId)` ensures that if a malicious or errant caller attempts to access a project belonging to Team B while Team A is active:
- The database query returns `null`.
- The use case returns `Result.NotFound`.
- No metadata (e.g., "Project exists but belongs to another team") is leaked to the UI or logs.

### Invariant 3: Engine-Level Foreign Key Invariants
Rather than relying solely on application logic to prevent orphan records:
- The SQLite table definition enforces `FOREIGN KEY (team_id) REFERENCES team_record(id) ON DELETE RESTRICT`.
- If an insert or update violates referential integrity, SQLite rejects the operation immediately.
- Driver factories on both JVM and Android explicitly turn foreign keys on, eliminating driver-level discrepancies.

---

## 4. Engineering Challenges, Diagnostics, and Resolutions

### Challenge 1: SQLite Connection Pooling Disabling Foreign Keys on Desktop
- **Problem:**
  By default, the SQLite engine disables foreign key enforcement unless explicitly enabled via `PRAGMA foreign_keys = ON;` on *every opened connection*. In desktop unit tests and runtime, calling `driver.execute(null, "PRAGMA foreign_keys = ON;", 0)` immediately after instantiation succeeded for the initial connection, but subsequent pooled connections defaulted back to `foreign_keys = 0`.
- **Diagnostic:**
  An integration test (`insertingProjectWithNonExistentTeamFailsForeignKeyConstraint`) inserted a project with a random non-existent `TeamId`. The insert unexpectedly succeeded instead of throwing an SQLite constraint violation.
- **Failed Attempt:**
  Attempted to run the PRAGMA execution in repository initialization. This failed because repository methods check out connections from the driver pool dynamically.
- **What Worked:**
  Configured connection properties at the driver factory level. In `DesktopDatabaseDriverFactory.kt`:
  ```kotlin
  val properties = Properties().apply {
      put("foreign_keys", "on")
  }
  return JdbcSqliteDriver(jdbcUrl, properties)
  ```
  On Android, overridden in `AndroidSqliteDriver.Callback`:
  ```kotlin
  override fun onConfigure(db: SupportSQLiteDatabase) {
      super.onConfigure(db)
      db.setForeignKeyConstraintsEnabled(true)
  }
  ```
  Both platforms now strictly reject orphan records at the engine level.

---

### Challenge 2: SQLDelight Migration Harness Multi-Statement DDL Truncation
- **Problem:**
  In `DatabaseMigrationV2ToV3Test.kt`, setting up the initial v1 and v2 schemas using multi-statement DDL strings (e.g., `"CREATE TABLE a (...); CREATE TABLE b (...);"` passed to `driver.execute(...)`) caused subsequent migration steps to fail with `no such table: draft_record`.
- **Diagnostic:**
  The SQLite JDBC driver's native `execute` wrapper executes only the first statement up to the first semicolon in compound SQL strings, silently ignoring all remaining statements.
- **Failed Attempt:**
  Attempted to wrap the DDL in an explicit `BEGIN TRANSACTION ... COMMIT;` block. SQLite JDBC still only executed the `BEGIN` statement.
- **What Worked:**
  Split schema definition scripts into discrete, single-statement SQL commands and executed them sequentially:
  ```kotlin
  val ddlStatements = listOf(
      "CREATE TABLE team_record (...);",
      "CREATE TABLE session_record (...);",
      "CREATE TABLE draft_record (...);"
  )
  ddlStatements.forEach { statement ->
      driver.execute(null, statement, 0)
  }
  ```
  The migration test suite successfully validates both `v1 -> v2 -> v3` and `v2 -> v3` migration paths with pre-existing team, session, and draft data intact.

---

### Challenge 3: Package Structure and JUnit Test Runner Cascades
- **Problem:**
  Initial application use case drafts were placed in a subpackage `com.teamhub.application.usecases.project`, and unit tests were placed in `desktopTest` using ad-hoc local mock classes. Running Gradle tests failed with JUnit reflection errors (`InvalidTestClassError`) and compile errors due to package path divergence from the rest of the application.
- **Diagnostic:**
  The codebase follows a flat architectural convention established in TH-01/TH-02:
  - All use cases reside in `com.teamhub.application`.
  - All unit/use case tests reside in `commonTest` using shared fakes from `com.teamhub.testing.Fakes.kt` under `kotlinx.coroutines.test.runTest`.
- **What Worked:**
  1. Flattened all use cases directly into `com.teamhub.application`.
  2. Implemented a thread-safe `FakeProjectRepository` inside `commonTest/kotlin/com/teamhub/testing/Fakes.kt`.
  3. Relocated all six use case test suites to `commonTest`.
  4. Updated `FakeIdGenerator` atomically to implement `newProjectId()`.

---

### Challenge 4: Mobile Viewport Distortion and Action Bar Collision
- **Problem:**
  During Android APK testing on physical hardware, two visual defects emerged:
  1. The top navigation bar in `ProjectDirectoryView` truncated the "← Back" button on portrait screens (~360–390dp width).
  2. The team identity and domain cards in `TeamWorkspaceScreen` had excessive vertical whitespace, pushing product domains far below the viewport fold.
- **Diagnostic:**
  The layout used fixed row constraints (`Row(horizontalArrangement = SpaceBetween)`) and fixed desktop card widths (`220.dp`). On a 360dp phone screen, elements overflowed horizontally or wrapped with large whitespace gaps, and desktop-oriented spacers (`32.dp`) caused layout stretching.
- **Failed Attempt:**
  Wrapping the top bar in a horizontal scrollable row preserved button visibility but created an awkward horizontal panning experience on mobile devices.
- **What Worked:**
  1. Converted top action bars to `FlowRow(horizontalArrangement = SpaceBetween, verticalArrangement = spacedBy(8.dp))` with `Alignment.CenterVertically`.
  2. Adjusted domain card widths to an adaptive `200.dp` with compact padding (`14.dp`).
  3. Reduced vertical spacers from `32.dp` to `20.dp` on workspace landing views.
  4. Tested on both Android portrait and Desktop window sizes to confirm fluid reflow without clipping.

---

## 5. Verification & Test Metrics

### 5.1 Automated Test Suite
- **Baseline Test Suite (TH-02.5):** 111 tests passing.
- **New Automated Tests (TH-03):** 18 tests added.
  - `ProjectTest.kt` (Domain validation & lifecycle invariants)
  - `DatabaseMigrationV2ToV3Test.kt` (Multi-version migration & data retention)
  - `SqlDelightProjectRepositoryTest.kt` (Foreign key enforcement & CRUD queries)
  - `CreateProjectUseCaseTest.kt` (Active-team validation & creation)
  - `ListProjectsUseCaseTest.kt` (Active/Archived filtering & isolation)
  - `GetProjectByIdUseCaseTest.kt` (Cross-team uniform 404 behavior)
  - `UpdateProjectUseCaseTest.kt` (Mutation validation & field preservation)
  - `ArchiveProjectUseCaseTest.kt` (State transition to ARCHIVED)
  - `RestoreProjectUseCaseTest.kt` (State transition to ACTIVE)
  - `TeamHubViewModelTest.kt` (Presentation state & directory navigation)
- **Total Test Suite:** **129 passing / 0 failing / 0 skipped** (Execution time: ~23s).

### 5.2 Build & Runtime Artifacts Verified
1. **Windows Desktop JVM:**
   - Command: `./gradlew :composeApp:run`
   - Verified: Live multi-team switching, project directory tabs, project modal creation, editing, archiving, and cross-team isolation.
2. **Android Mobile Debug APK:**
   - Command: `./gradlew :composeApp:assembleDebug`
   - Artifact: `composeApp/build/outputs/apk/debug/composeApp-debug.apk`
   - Verified: Physical Android device deployment confirming responsive `FlowRow` headers, correct touch target dimensions, back navigation, and SQLite foreign key enforcement.

---

## 6. Architectural Sign-Off

Milestone **TH-03** is complete, fully verified, and ready for release tagging. The system architecture upholds strict team-scoped data isolation across all layers without technical debt or regressions to existing workspace, session, or draft capabilities.