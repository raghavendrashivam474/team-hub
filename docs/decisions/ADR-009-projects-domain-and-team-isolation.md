# ADR-009: Projects Domain, Team-Scoped Data Isolation, Schema v3, and Multiplatform Constraint Enforcement

## Status
Accepted

## Date
2026-12-17

## Decision Owner
Team Hub Architecture

## Context
In TH-01, TH-02, and TH-02.5, Team Hub established the foundational multi-team workspace, session continuity, and draft autosave/recovery. Teams are persistent organizational aggregates with unique identities.

To deliver **TH-03 — Projects Domain & Team-Scoped Data Isolation**, Team Hub must introduce projects as first-class domain entities. Each project is managed within the workspace of exactly one owning team. To ensure long-term architectural integrity, we must solve five challenges:
1. **Ownership vs. Identity:** Projects must be owned by exactly one team in the initial manifestation while preserving the possibility of future multi-team collaboration without rewriting project identity.
2. **Authoritative Team Isolation:** Cross-team access or leakage must be impossible at the domain, application, and persistence layers—not merely filtered in presentation logic. Caller-supplied `TeamId` parameters must not be trusted as the sole authority.
3. **Database Schema Evolution (v3):** The database schema must evolve from version 2 to version 3 without mutating, dropping, or corrupting existing team, session, or draft records.
4. **Deterministic Multiplatform Foreign Key Enforcement:** SQLite does not enforce foreign keys by default. Both Windows Desktop (`JdbcSqliteDriver`) and Android (`AndroidSqliteDriver`) must guarantee relational integrity and prevent orphan records.
5. **Workspace Navigation Hierarchy:** Project management must integrate into the active team workspace without corrupting top-level session restoration or blurring the agreed distinction between the Minimal Home Screen and Workspace Landing.

## Decision

1. **Project Domain Aggregate & Invariants:**
   - Identity: `ProjectId` (`@JvmInline value class`) is minted by `IdGenerator.newProjectId()` as `"project-${Uuid.random()}"`. Identity is never derived from project name or owning team ID.
   - Value Classes: `ProjectName` (1–50 characters, trimmed, never blank) and `ProjectDescription` (optional, trimmed, max 500 characters, empty normalized to `null`).
   - Timestamps: `createdAtEpochMillis: Long` and `updatedAtEpochMillis: Long` supplied by `TimeProvider.nowEpochMillis()`, adhering strictly to established Team Hub epoch-millisecond conventions.
   - Lifecycle: `ProjectStatus` enum (`ACTIVE`, `ARCHIVED`). Future states (`DRAFT`, `PAUSED`, `COMPLETED`) and permanent deletion are intentionally excluded. Status transitions are centralized on domain methods (`project.archived(now)`, `project.restored(now)`).
   - Immutability: `id`, `teamId`, and `createdAtEpochMillis` cannot be mutated after creation. Updates produce new immutable instances via `project.renamed(...)`.

2. **Authoritative Active-Team Context Contract:**
   - No project use case accepts a caller-supplied `TeamId` parameter.
   - Every project application use case (`CreateProjectUseCase`, `ListProjectsUseCase`, `GetProjectByIdUseCase`, `UpdateProjectUseCase`, `ArchiveProjectUseCase`, `RestoreProjectUseCase`) resolves the authoritative active team from `SessionRepository.getSession()` and validates its existence via `TeamRepository.getTeamById(activeTeamId)`.
   - If the active session is missing, stale, or invalid, the operation rejects execution with a typed result (`NoActiveTeam`, `ActiveTeamInvalid`).
   - If a project does not exist or belongs to another team, retrieval and mutation use cases return a uniform `NotFound` result, preventing cross-team existence probing.

3. **Schema v3 & Migration (`2.sqm`):**
   - Schema version advances from 2 to 3 via `composeApp/src/commonMain/sqldelight/com/teamhub/db/2.sqm`.
   - `project_record` table definition:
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
   - Queries use strict team scoping (`WHERE team_id = ? AND status = ?` and `WHERE id = ? AND team_id = ?`). No global query by ID exists.
   - Project insertion uses explicit `INSERT INTO project_record` (not `INSERT OR REPLACE`) so that primary key collisions fail loudly rather than silently overwriting records.

4. **Multiplatform Foreign-Key Enforcement:**
   - **Windows Desktop:** `DesktopDatabaseDriverFactory` executes `PRAGMA foreign_keys = ON;` immediately upon connection creation before initializing or migrating schemas.
   - **Android:** `AndroidDatabaseDriverFactory` passes an explicit `AndroidSqliteDriver.Callback` that invokes `db.setForeignKeyConstraintsEnabled(true)` in `onConfigure(db)`.
   - Automated integration tests verify that inserting orphan projects fails with `ProjectPersistenceException` on both platforms.

5. **Nested Workspace Navigation (`WorkspaceRoute`):**
   - Top-level `NavigationDestination` enum remains unchanged (`WELCOME`, `CREATE_TEAM`, `TEAM_SELECTION`, `WORKSPACE`), ensuring backward compatibility and clean session restoration.
   - Navigation within `TeamHubState.Workspace` is governed by a sealed `WorkspaceRoute`:
     - `WorkspaceRoute.Home` — Minimal Home Screen (team greeting, active-team chip, "Open Workspace" entry point).
     - `WorkspaceRoute.Landing` — Workspace Landing (team overview, identity card, and Product Domains directory).
     - `WorkspaceRoute.ProjectDirectory` — Active / Archived project directory and creation modal.
     - `WorkspaceRoute.ProjectOverview(projectId)` — Dedicated project overview and metadata.
     - `WorkspaceRoute.ProjectEdit(projectId)` — Dedicated project editing screen.
   - Switching active teams deterministically resets `route` to `WorkspaceRoute.Home` and clears project directory state.

6. **Port & System Adapter Updates:**
   - `IdGenerator` port adds `fun newProjectId(): ProjectId`.
   - `UuidIdGenerator` and `FakeIdGenerator` implement `newProjectId()` atomically to prevent constructor cascades or runtime stub failures.
   - `ProjectRepository` port declares team-scoped persistence SPI, throwing `ProjectPersistenceException`.

## Consequences

### Positive
- Strict, multi-layered data isolation: database foreign keys, scoped SQL queries, and application-level active-team context validation guarantee that Team Alpha's projects are never exposed or mutated under Team Beta's context.
- Zero data loss: Schema v3 migration seamlessly preserves all historical v1/v2 team, session, and draft data.
- Stable top-level architecture: `NavigationDestination`, `SessionState`, and existing draft recovery remain intact.
- Clear product progression: Minimal Home Screen and Workspace Landing provide distinct, lightweight stepping stones into project management.

### Negative / Trade-Offs
- Existing migration test (`DatabaseSchemaMigrationTest`) asserting `user_version == 2L` must be updated to assert `3L` to reflect schema evolution.
- ViewModels and main entry points must instantiate and wire six new project use cases.

### Neutral
- Projects currently form a flat directory without folders, categories, or many-to-many team associations.