# TH-03 Verification Report — Projects Domain & Team-Scoped Data Isolation

## 1. Executive Summary
- **Milestone:** TH-03 — Projects Domain & Team-Scoped Data Isolation
- **Baseline:** v-TH-0.2.5 (commit `cd0db3f`)
- **Status:** Complete & Fully Verified
- **Total Passing Automated Tests:** 129 tests (0 failures, 0 skipped, up from 111 in TH-02.5 baseline)
- **Target Platforms:** Windows Desktop (JVM) & Android Mobile

---

## 2. Automated Commands Executed & Test Results

### 2.1 Desktop Automated Tests
```powershell
./gradlew desktopTest

```

* **Result:** `BUILD SUCCESSFUL` (All 129 unit, integration, migration, use case, and presentation tests passed in 23s)

### 2.2 Android Compilation & Packaging

```powershell
./gradlew :composeApp:assembleDebug

```

* **Result:** `BUILD SUCCESSFUL` (Debug APK generated at `composeApp/build/outputs/apk/debug/composeApp-debug.apk`)

### 2.3 Cross-Platform Runtime Verification

* **Windows Desktop Runtime (`./gradlew :composeApp:run`):**
* Verified multi-team switching, project creation modal, active/archived directory tab filtering, project detail inspection, project editing, archiving, and restoration.
* Verified cross-team data isolation: switching between teams displays only projects belonging to the active team.


* **Android Device Runtime (Debug APK):**
* Verified on physical Android device: team switcher, project directory, project overview, edit project screen, responsive top-bar wrapping via `FlowRow`, and adaptive card sizing.



---

## 3. Scope & Requirement Verification Matrix

| Requirement | Description | Status | Verification Evidence |
| --- | --- | --- | --- |
| **PRJ-01** | Project Domain Model & Validation | Verified | `ProjectTest.kt` (Name: 1–50 chars, Description: 0–500 chars, status transitions, immutability) |
| **PRJ-02** | Schema v3 Migration (`2.sqm`) | Verified | `DatabaseMigrationV2ToV3Test.kt` (Tested v1 -> v2 -> v3 and v2 -> v3 with pre-existing team, session, and draft data without data loss) |
| **PRJ-03** | SQLite Foreign Key Enforcement | Verified | `SqlDelightProjectRepositoryTest.insertingProjectWithNonExistentTeamFailsForeignKeyConstraint` on Desktop (`JdbcSqliteDriver` with `foreign_keys=on`) and Android (`AndroidSqliteDriver.Callback` with `setForeignKeyConstraintsEnabled(true)`) |
| **PRJ-04** | Authoritative Active-Team Resolution | Verified | `CreateProjectUseCaseTest`, `ListProjectsUseCaseTest`, `GetProjectByIdUseCaseTest`, `UpdateProjectUseCaseTest`, `ArchiveProjectUseCaseTest`, `RestoreProjectUseCaseTest` (All resolve active team strictly from `SessionRepository` and verify existence in `TeamRepository`) |
| **PRJ-05** | Team-Scoped Project Listing | Verified | `ListProjectsUseCaseTest` (Active vs Archived filtering scoped strictly to active team) |
| **PRJ-06** | Cross-Team Isolation & Uniform 404 | Verified | `GetProjectByIdUseCaseTest.returnsNotFoundWhenProjectBelongsToDifferentTeam` (Uniform `NotFound` returned without leaking cross-team project existence) |
| **PRJ-07** | Project Editing, Archiving & Restoration | Verified | `UpdateProjectUseCaseTest`, `ArchiveProjectUseCaseTest`, `RestoreProjectUseCaseTest` |
| **PRJ-08** | Nested Workspace Navigation | Verified | `WorkspaceRoute` (`Home`, `Landing`, `ProjectDirectory`, `ProjectOverview`, `ProjectEdit`) tested within `TeamHubState.Workspace` without modifying global `NavigationDestination` enum |
| **PRJ-09** | Regression Safety | Verified | All 111 baseline tests (TH-01, TH-02, TH-02.5) continue to pass unaltered alongside 18 new TH-03 tests |

---

## 4. Platform Verification Summary

* **Windows Desktop:**
* Full automated suite passes with 129 tests.
* In-memory and file-backed SQLite connections enforce `PRAGMA foreign_keys = ON`.
* Process restarts preserve team and project associations.


* **Android:**
* Compiles cleanly with zero deprecation errors in application code.
* `AndroidDatabaseDriverFactory` applies `db.setForeignKeyConstraintsEnabled(true)` in driver callback.
* Mobile UI verified with adaptive `FlowRow` headers, responsive card widths (`200.dp`), and touch-friendly padding.