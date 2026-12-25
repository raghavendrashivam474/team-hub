# TH-04 — Architecture Review & Repository Inspection Report

**Milestone:** TH-04 — Team Knowledge & Continuity Foundation  
**Baseline Commit:** `df5c75b` (tag: `v-TH-0.3.5`)  
**Branch:** `feat/th-04-team-knowledge`  
**Status:** Stage 0 Complete — Implementation Plan Approved  

---

## 1. Executive Summary

A thorough repository inspection was conducted on baseline `df5c75b`. The codebase implements a modular monolith using Hexagonal Architecture (Ports and Adapters) with Kotlin Multiplatform, Compose Multiplatform, SQLDelight, and SQLite.

All baseline desktop and common tests pass cleanly (15 actionable tasks up-to-date).

The architecture review confirms that Team Knowledge can be introduced cleanly as an independent, team-scoped domain aggregate without altering, destabilizing, or coupling to the existing Project management domain or session infrastructure.

---

## 2. Key Architecture Findings & Actual Paths

### 2.1 Domain Layer (`composeApp/src/commonMain/kotlin/com/teamhub/domain/`)
- Value objects use `@JvmInline value class` with strict `init` blocks and `from()` / `fromNullable()` companion validators.
- Entities are immutable `data class` models with explicit transformation methods (`renamed`, `archived`).
- Domain invariants are completely decoupled from UI (Compose) and Persistence (SQLDelight).

### 2.2 Ports (`composeApp/src/commonMain/kotlin/com/teamhub/ports/`)
- `TeamRepository`, `ProjectRepository`, `SessionRepository`, `DraftRepository`.
- Each repository port is paired with a domain-specific persistence exception (`ProjectPersistenceException`, `TeamPersistenceException`).
- `IdGenerator` acts as the port for minting domain IDs (`newTeamId()`, `newProjectId()`, `newDraftId()`). We must extend it with `newKnowledgeEntryId(): KnowledgeEntryId`.

### 2.3 Application Use Cases (`composeApp/src/commonMain/kotlin/com/teamhub/application/`)
- Use cases follow a uniform command/query signature with explicit sealed result interfaces (`Success`, `ValidationError`, `NoActiveTeam`, `ActiveTeamNotFound`, `PersistenceError`).
- Team isolation is enforced at the use case entry point:
  1. Retrieve active session via `sessionRepository.getSession()`.
  2. Guard against missing session or `null` `activeTeamId`.
  3. Verify team exists in `teamRepository.getTeamById(teamId)`.
  4. Perform operation strictly scoped by `teamId`.

### 2.4 Persistence Adapter (`composeApp/src/commonMain/kotlin/com/teamhub/adapters/persistence/`)
- Driven adapter: `SqlDelightProjectRepository` uses typed queries from `TeamHubDatabase.sq`.
- All database interactions are dispatched via `withContext(ioDispatcher)`.
- SQL/Driver errors are caught and wrapped in `*PersistenceException` so SQLDelight never leaks outside the adapter.
- Internal records (`*_record`) are mapped via private `toDomain()` extension functions.

### 2.5 Database Schema & Migrations (`composeApp/src/commonMain/sqldelight/com/teamhub/db/`)
- Current schema state:
  - Base schema defined in `TeamHubDatabase.sq` (schema v1: `team_record`).
  - Migration `1.sqm` (v1 → v2: `session_record`, `draft_record`).
  - Migration `2.sqm` (v2 → v3: `project_record` and index).
- **TH-04 Schema Upgrade:** Requires **`3.sqm`** taking schema from version 3 to version 4.
- Table: `knowledge_entry_record` with foreign key `FOREIGN KEY (team_id) REFERENCES team_record(id) ON DELETE RESTRICT`.
- Dedicated indexes for team-scoped ordering (`team_id, updated_at_epoch_millis DESC`) and category filtering.

### 2.6 Presentation & Shell Integration (`composeApp/src/commonMain/kotlin/com/teamhub/presentation/`)
- Top-level destination: `NavigationDestination.WORKSPACE`.
- Workspace nested navigation: `WorkspaceRoute` sealed interface (`Home`, `Landing`, `ProjectDirectory`, `ProjectOverview`, `ProjectEdit`).
- Shell & Nav Panel: `ContextualNavPanel.kt` renders workspace navigation items. The Knowledge domain will be added as a first-class navigation item:
  - Route: `WorkspaceRoute.KnowledgeDirectory`, `WorkspaceRoute.KnowledgeEntryView`, `WorkspaceRoute.KnowledgeEntryEdit`.
- Presentation State: `TeamHubState.Workspace` will hold knowledge entries, selected entry, filters, search query, and dialog states.
- ViewModel: `TeamHubViewModel.kt` coordinates use cases with manual constructor injection in `Main.kt` (Desktop) and `MainActivity.kt` (Android).

---

## 3. Preserved Decisions & Architectural Safeguards

1. **No Backend or Cloud Sync:** Local-first architecture preserved.
2. **Team Ownership, Not Project Ownership:** Knowledge entries reference `team_id`, never `project_id`.
3. **No Direct UI-to-Database Access:** All UI actions invoke ViewModels, which call Use Cases, which access Repositories through Ports.
4. **Referential Integrity:** Enforced at database level via SQLite foreign keys (`PRAGMA foreign_keys = ON`).
5. **No Destructive Migrations:** Historical migrations (`1.sqm`, `2.sqm`) remain untouched. V3 data survives upgrade to V4 intact.

---

## 4. Implementation Roadmap
- **Stage 1:** Domain Model & Ports (`KnowledgeEntry`, `KnowledgeEntryId`, `KnowledgeCategory`, `KnowledgeRepository`, `IdGenerator` update).
- **Stage 2:** Persistence (`3.sqm` migration, `knowledge_entry_record` queries in `TeamHubDatabase.sq`, `SqlDelightKnowledgeRepository`, migration tests).
- **Stage 3:** Application Use Cases (`CreateKnowledgeEntry`, `ListKnowledgeEntries`, `GetKnowledgeEntryById`, `UpdateKnowledgeEntry`, `DeleteKnowledgeEntry`, `SearchKnowledgeEntries`).
- **Stage 4:** Presentation Integration (`WorkspaceRoute`, `ContextualNavPanel`, Knowledge screens/views, `TeamHubState`, `TeamHubViewModel`, `Main.kt`, `MainActivity.kt`).
- **Stage 5:** Reliability, Regression, & Migration Verification.
- **Stage 6:** Final Documentation & Closure.
