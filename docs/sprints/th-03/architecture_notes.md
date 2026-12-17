# TH-03 Architecture Notes — Projects Domain & Isolation Invariants

## 1. Architectural Boundaries & Data Flow

```text
[Presentation Layer]
  │ WorkspaceRoute (Home -> Landing -> ProjectDirectory -> ProjectOverview -> ProjectEdit)
  ▼
[Application Layer]
  │ CreateProjectUseCase / ListProjectsUseCase / GetProjectByIdUseCase / UpdateProjectUseCase / etc.
  │ ├── Step 1: Resolve authoritative active TeamId from SessionRepository
  │ ├── Step 2: Verify active Team exists in TeamRepository
  │ └── Step 3: Invoke ProjectRepository with validated TeamId
  ▼
[Ports (Driven SPI)]
  │ ProjectRepository, IdGenerator, TimeProvider
  ▼
[Adapters Layer]
  │ SqlDelightProjectRepository (Dispatchers.IO + ProjectPersistenceException wrapping)
  ▼
[Persistence Engine]
  SQLite DB (Schema v3 via 2.sqm, PRAGMA foreign_keys = ON, ON DELETE RESTRICT)

```

## 2. Invariant Rules

1. **No Caller TeamId:** Application use cases do not accept `TeamId` parameters from callers. Active team identity is resolved strictly from persisted session state.
2. **Persistence Scoping:** Every SQLDelight query for projects requires `team_id = ?`. Global retrieval queries are prohibited.
3. **Primary Key Collision Handling:** Project insertion uses `INSERT INTO project_record` rather than `INSERT OR REPLACE` to guarantee uniqueness and prevent silent overwrites.
4. **Relational Integrity:** Foreign key enforcement is explicitly activated at driver creation for both `JdbcSqliteDriver` (Desktop) and `AndroidSqliteDriver` (Android).
5. **Session Isolation:** Switching active teams via `SwitchActiveTeamUseCase` immediately resets the workspace view to `WorkspaceRoute.Home`, preventing state cross-contamination in the UI.

## 3. Engineering Challenges, Diagnostics & Effective Resolutions

### Challenge 1: SQLite Multi-Statement DDL Execution in Migration Tests

* **Symptom:** Migration integration tests failed with missing tables (e.g., `draft_record` not found during `2.sqm` migration).
* **Root Cause Analysis:** `JdbcSqliteDriver.execute(...)` does not support batch multi-statement strings (`CREATE TABLE team...; CREATE TABLE draft...;`). Under SQLite JDBC, only the first statement was executed; subsequent statements were silently ignored.
* **Attempted Fixes:** Appending semicolons and line breaks in a single `driver.execute` call.
* **Effective Resolution:** Split schema DDL scripts into discrete statement strings and executed each statement individually through `driver.execute(null, statement, 0)`.

### Challenge 2: Connection Pool Foreign Key Enforcement on Desktop SQLite

* **Symptom:** Foreign key constraint violation test failed to reject orphaned projects when tested on file-backed SQLite connections.
* **Root Cause Analysis:** Executing `PRAGMA foreign_keys = ON;` once on a `JdbcSqliteDriver` instance sets the pragma only on the immediate connection. Subsequent connections acquired by the pool defaulted to SQLite's default of `foreign_keys = OFF`.
* **Attempted Fixes:** Manually executing `PRAGMA foreign_keys = ON;` before each query.
* **Effective Resolution:** Configured driver initialization properties permanently via `Properties().apply { put("foreign_keys", "on") }` when instantiating `JdbcSqliteDriver(jdbcUrl, properties)`. This ensures all pooled connections inherit foreign key constraints.

### Challenge 3: Application Package Conventions & Domain Boundary Alignment

* **Symptom:** Initial implementation of `CreateProjectUseCase` failed compilation with unresolved references for `model`, `ports`, `Session`, and `TeamColor`.
* **Root Cause Analysis:** The newly drafted use case assumed a nested package convention (`com.teamhub.application.usecases.project`) and assumed entity signatures from other projects rather than matching Team Hub's established flat structure (`com.teamhub.application`, `com.teamhub.domain.SessionState`, `com.teamhub.domain.Team`, `com.teamhub.testing.Fake...`).
* **Attempted Fixes:** Ad-hoc import adjustments.
* **Effective Resolution:** Inspected existing use cases (`CreateTeamUseCase.kt`) and test fixtures (`commonTest/com/teamhub/testing/Fakes.kt`). Standardized the project use cases onto the established flat package structure, aligned method contracts with `.execute(...)`, utilized `SessionState`, and integrated the existing `FakeProjectRepository`, `FakeTeamRepository`, and `FakeSessionRepository` test fixtures.

### Challenge 4: Aggregate Mutation Method Naming Invariants

* **Symptom:** `UpdateProjectUseCase`, `ArchiveProjectUseCase`, and `RestoreProjectUseCase` initially failed compilation with unresolved references to `.rename()`, `.archive()`, and `.restore()`.
* **Root Cause Analysis:** `Project` aggregate declared past-participle mutation methods enforcing atomic timestamp updates: `renamed(name, description, updatedAtEpochMillis)`, `archived(updatedAtEpochMillis)`, and `restored(updatedAtEpochMillis)`.
* **Attempted Fixes:** Chaining separate attribute modifications.
* **Effective Resolution:** Called aggregate methods directly with authoritative timestamp (`timeProvider.nowEpochMillis()`), ensuring domain invariant checks (`check(status.canTransitionTo(...))`) and timestamps are maintained atomically.