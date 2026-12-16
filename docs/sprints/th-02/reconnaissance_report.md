# SPRINT RECONNAISSANCE REPORT: TH-02 (SESSION CONTINUITY & STATE RESTORATION)

**PROJECT:** Team Hub (`raghavendrashivam474/team-hub`)  
**DATE:** December 16, 2026  
**SPRINT:** TH-02 — Session Continuity & State Restoration  
**BASELINE COMMIT:** `2037997` (Release tag `v-TH-0.1`)  
**BRANCH:** `feat/th-02-session-continuity`  
**STATUS:** RECONNAISSANCE COMPLETE — BASELINE AUDITED & VERIFIED  

---

## 1. REPOSITORY STATE & BASELINE AUDIT

Before any implementation code was written, the repository was inspected strictly in accordance with Section 3 of the Junior Developer Implementation Brief.

### Git Verification (Brief §3.1 Step 1)
* **Release Baseline:** Tag `v-TH-0.1` verified at commit `203799762d4299902e8a1d2c8753e05c654f5b69`.
* **Working Tree:** Verified clean (0 uncommitted files, 0 tracked modifications).
* **Branch Lineage:** Main matched `origin/main` exactly. Feature branch `feat/th-02-session-continuity` branched directly from `2037997`.
* **History Preservation:** Prior milestones S0 (`v0.0`, commit `fbd77f8`) and TH-01 (`v-TH-0.1`, commit `2037997`) remain completely intact.

### Automated Test Baseline Execution (Brief §2.2 E & §13.6)
Execution of `./gradlew desktopTest` confirmed **31 / 31 tests passing (100%)** on JDK 21 (Azul / Eclipse Temurin):

| Test Suite Class | Tests | Failures | Skipped | Scope |
| :--- | :---: | :---: | :---: | :--- |
| `com.teamhub.domain.TeamIdTest` | 2 | 0 | 0 | Domain value invariants |
| `com.teamhub.domain.TeamNameTest` | 4 | 0 | 0 | Domain normalization & validation |
| `com.teamhub.domain.TeamDescriptionTest` | 5 | 0 | 0 | Domain optional value normalization |
| `com.teamhub.application.CreateTeamUseCaseTest` | 8 | 0 | 0 | Application workflow & error translation |
| `com.teamhub.application.GetCurrentTeamUseCaseTest` | 3 | 0 | 0 | Retrieval & empty/error outcomes |
| `com.teamhub.adapters.persistence.SqlDelightTeamRepositoryTest` | 5 | 0 | 0 | SQLite real file & in-memory persistence |
| `com.teamhub.presentation.TeamHubViewModelTest` | 4 | 0 | 0 | MVI state machine transitions |
| **TOTAL** | **31** | **0** | **0** | **All passing** |

---

## 2. PHYSICAL LAYOUT & ARCHITECTURE CONVENTIONS

### 2.1 Single Module Architecture (`:composeApp`)
Per ADR-006 and TH-01 architecture notes, the project uses a single Gradle module (`:composeApp`) with strict internal package encapsulation enforcing Hexagonal Architecture:

```text
composeApp/src/commonMain/kotlin/com/teamhub/
├── domain/                  <-- Pure Kotlin entities & value objects (zero dependencies)
│   ├── Team.kt
│   ├── TeamId.kt
│   ├── TeamName.kt
│   └── TeamDescription.kt
├── ports/                   <-- Technology-agnostic driven contracts & exceptions
│   ├── TeamRepository.kt    (includes TeamPersistenceException)
│   ├── IdGenerator.kt
│   └── TimeProvider.kt
├── application/             <-- Use cases coordinating business workflows
│   ├── CreateTeamUseCase.kt
│   └── GetCurrentTeamUseCase.kt
├── adapters/
│   ├── persistence/         <-- Driven SQLDelight persistence adapters
│   │   ├── DatabaseDriverFactory.kt (common interface)
│   │   └── SqlDelightTeamRepository.kt
│   └── system/              <-- Multiplatform UUID and time implementations
│       └── SystemAdapters.kt
└── presentation/            <-- Compose Multiplatform MVI state & UI
    ├── TeamHubState.kt
    ├── TeamHubViewModel.kt
    └── screens/
        ├── WelcomeScreen.kt
        ├── CreateTeamScreen.kt
        └── TeamWorkspaceScreen.kt

```

### 2.2 Platform Specifics

* **Windows Desktop (`desktopMain`):**
* **Entry point:** `com.teamhub.Main.kt` (`main()` Compose application).
* **SQLite Driver:** `DesktopDatabaseDriverFactory` using SQLDelight's `JdbcSqliteDriver`.
* **Database file:** `%LOCALAPPDATA%\TeamHub\teamhub.db`.
* **Schema versioning:** Uses `PRAGMA user_version`. Queries schema version on start; executes `TeamHubDatabase.Schema.create` if `0`, or `TeamHubDatabase.Schema.migrate` if `currentVersion < schemaVersion`. Sets `PRAGMA user_version = schemaVersion`.


* **Android (`androidMain`):**
* **Entry point:** `com.teamhub.MainActivity.kt` (`ComponentActivity` hosting Compose `setContent`).
* **SQLite Driver:** `AndroidDatabaseDriverFactory` using `AndroidSqliteDriver(schema = TeamHubDatabase.Schema, context = context, name = "teamhub.db")`.
* **Database file:** `/data/data/com.teamhub/databases/teamhub.db` (application-private, survives activity destruction, force-stops, and device restarts).



---

## 3. CURRENT DATABASE SCHEMA (TH-01 BASELINE)

Defined in `composeApp/src/commonMain/sqldelight/com/teamhub/db/TeamHubDatabase.sq`:

```sql
CREATE TABLE team_record (
    id TEXT NOT NULL PRIMARY KEY,
    name TEXT NOT NULL,
    description TEXT,
    created_at_epoch_millis INTEGER NOT NULL
);

insertTeam:
INSERT OR REPLACE INTO team_record(
    id,
    name,
    description,
    created_at_epoch_millis
) VALUES (?, ?, ?, ?);

selectCurrentTeam:
SELECT
    id,
    name,
    description,
    created_at_epoch_millis
FROM team_record
ORDER BY created_at_epoch_millis DESC
LIMIT 1;

```

* **Current SQLDelight Schema Version:** `1`
* **Live Database State:** Live desktop database exists at `%LOCALAPPDATA%\TeamHub\teamhub.db` containing committed team **Aryntra** from TH-01 verification.

---

## 4. CURRENT UI STATE MACHINE & NAVIGATION BEHAVIOR

The presentation layer is governed by `TeamHubViewModel` exposing `StateFlow<TeamHubState>`:

* **State variants:**
* `TeamHubState.Loading`
* `TeamHubState.Welcome`
* `TeamHubState.CreateTeam(nameInput, descriptionInput, validationError, isSubmitting, errorMessage)`
* `TeamHubState.Workspace(team)`
* `TeamHubState.Error(message)`


* **Current Navigation Limitations:**
* On launch, `restoreInitialState()` calls `GetCurrentTeamUseCase.execute()`. If a team exists, it unconditionally navigates to `TeamHubState.Workspace(team)`. If no team exists, it navigates to `TeamHubState.Welcome`.
* There is no persistence of intermediate navigation: if the user was on `CreateTeamScreen` filling in a form and exited, relaunch completely loses their input and returns them to `WelcomeScreen`.
* The form input on `CreateTeamScreen` is held entirely in transient memory in `TeamHubState.CreateTeam`. Process termination discards it immediately.



---

## 5. CAPABILITY GAPS RELEVANT TO SPRINT TH-02

Per Brief §2.3 and §5, the following capabilities are currently completely absent:

1. **Session Persistence (TH-02.1):** No mechanism to save or restore the last active route/destination, active team ID, or active workspace sub-view.
2. **Reusable Draft Foundation (TH-02.2):** No draft entity, draft repository port, or durable storage table. Drafts must remain isolated from committed records (`team_record`).
3. **Hybrid Autosave (TH-02.3):** No debounced background persistence, no periodic safeguard timer, no lifecycle transition flush, and no UI save status indication (`Saving...`, `Saved`, `Unsaved changes`, `Save failed`).
4. **Draft Recovery & Cold-Start Restoration (TH-02.4):** On startup, drafts are neither discovered nor presented. An interrupted creation or edit has no recovery flow.
5. **Draft Comparison & Inspection (TH-02.5):** No field-level or full-version comparison between a recovered draft and any committed record.
6. **Draft Lifecycle & Safe Cleanup (TH-02.6):** No tracking of draft lifecycle status (`ACTIVE`, `SAVED`, `RECOVERABLE`, `DISCARDED`), no stale-draft detection, and no user-controlled cleanup UI.

---

## 6. COMPATIBILITY RISKS & ARCHITECTURAL BOUNDARIES

### 6.1 Database Schema Evolution (Preservation Rule)

* **Risk:** Changing `TeamHubDatabase.sq` without a proper SQLDelight migration could break existing installations or wipe existing `team_record` data (including the verified **Aryntra** database on Windows).
* **Mitigation Strategy:**
* **Additive table creation only:** Define `session_record` and `draft_record` tables alongside `team_record`.
* Create SQLDelight migration file `composeApp/src/commonMain/sqldelight/com/teamhub/db/1.sqm` containing the `CREATE TABLE session_record` and `CREATE TABLE draft_record` DDL.
* Verify automated schema migration from `v1` to `v2` in `desktopTest` against a real `v1` SQLite database file before merging.
* Both `DesktopDatabaseDriverFactory` and `AndroidDatabaseDriverFactory` already invoke `TeamHubDatabase.Schema.migrate()`, ensuring seamless upgrade.



### 6.2 Architectural Independence (No Silent ADR Contradictions)

* No additional Gradle submodules will be introduced; hexagonal boundaries remain encapsulated at the package level inside `:composeApp`.
* No remote sync dependencies (Supabase, PowerSync, Turso, Ktor client, Ktor server) will be added.
* No global event buses or static service locators will be added; dependencies continue to be wired cleanly through constructors into `TeamHubViewModel`.
* **Decision Capsules** concept will be preserved purely as documentation under `docs/product/future-capabilities/DECISION_CAPSULES.md`, with zero production code footprint.

---

## 7. RECOMMENDED IMPLEMENTATION PHASES & SEQUENCING

### Phase 1: Design & Persistence Foundation

* Define pure domain models: `SessionState`, `Draft`, `DraftId`, `DraftStatus`, `DraftMetadata`.
* Define ports: `SessionRepository`, `DraftRepository`.
* Design schema additions in `TeamHubDatabase.sq` and migration `1.sqm`.
* Write sprint specification and implementation plan docs.

### Phase 2: Session Persistence

* Implement `SqlDelightSessionRepository`.
* Implement `SaveSessionUseCase` and `RestoreSessionUseCase`.
* Wire session restoration into application startup with safe fallback.

### Phase 3: Reusable Draft Foundation

* Implement `SqlDelightDraftRepository`.
* Unit tests for draft CRUD and schema migration `v1` -> `v2`.

### Phase 4: Hybrid Autosave Engine

* Implement autosave coordinator with debouncing, periodic safeguard, and save-status flow (`SavedState`: `Idle`, `Saving`, `Saved`, `UnsavedChanges`, `Error`).
* Integrate autosave into `CreateTeamScreen` as the primary demonstration workflow.

### Phase 5: Draft Recovery & Comparison

* Implement `RecoverDraftsUseCase` and `CompareDraftUseCase`.
* Implement recovery banner and side-by-side / full-version inspection UI.

### Phase 6: Draft Lifecycle & Safe Cleanup

* Implement stale draft classification and user-controlled discard/purge workflows with confirmation safeguards.

### Phase 7: Platform Verification & Documentation

* Author `DECISION_CAPSULES.md`.
* Desktop cold-restart & kill-simulation testing.
* Android APK build and lifecycle verification.
* Final verification and completion reports.

---

## 8. PHASE 0 EXIT GATE APPROVAL

Reconnaissance is complete, the repository baseline is confirmed, all 31 baseline tests are green, and the implementation sequence is fully mapped. Ready to proceed to **Phase 1 (Design & Persistence Foundation)**.