# SPRINT SPECIFICATION: TH-02 (SESSION CONTINUITY & STATE RESTORATION)

**PROJECT:** Team Hub (`raghavendrashivam474/team-hub`)  
**SPRINT:** TH-02 — Session Continuity & State Restoration  
**RELEASE TARGET:** `v-TH-0.2`  
**BASE COMMIT:** `2037997` (tag: `v-TH-0.1`)  
**BRANCH:** `feat/th-02-session-continuity`  
**STATUS:** APPROVED SPECIFICATION  

---

## 1. SPRINT OBJECTIVE & CORE PRINCIPLE

Evolve the Team Hub application from a restart-resilient team record into a persistent working environment that remembers where users were, preserves unfinished form input as durable drafts across unexpected terminations, and empowers users with transparent recovery inspection.

> **Core Principle:** Team Hub remembers where the user was, preserves what they were working on, and allows them to continue without unnecessarily repeating previous actions. The application must remain fully usable without an internet connection.

---

## 2. FUNCTIONAL REQUIREMENTS MATRIX

| Requirement ID | Capability Area | Description & Invariants |
| :--- | :--- | :--- |
| **TH-02.1** | **Session Persistence** | Persist and automatically restore last active team ID, screen destination, and workspace context. Safe fallback to Welcome or Workspace on corrupted/invalid session. |
| **TH-02.2** | **Reusable Draft Management** | Generic domain entity and persistence port for editable records (`Draft`, `DraftId`, `DraftType`, `DraftStatus`). Isolated from committed `team_record`. Demonstrated in `CreateTeamScreen`. |
| **TH-02.3** | **Hybrid Autosave Engine** | Multi-trigger save: (1) Debounced inactivity (800ms), (2) Periodic safeguard (30s), (3) Lifecycle flush on background/window close. Explicit UI status (`Saving...`, `Saved`, `Unsaved changes`, `Save failed`). |
| **TH-02.4** | **Draft Recovery** | Cold-start draft discovery, validation, and presentation of recovery options (`Continue Editing`, `Inspect Differences`, `Discard Draft`). Never silently overwrite committed data. |
| **TH-02.5** | **Draft Comparison & Inspection** | Field-level diff calculation and side-by-side / full-version inspection of recovered draft vs. current committed state. |
| **TH-02.6** | **Draft Lifecycle & Safe Cleanup** | Explicit status transitions (`ACTIVE`, `SAVED`, `RECOVERABLE`, `DISCARDED`). Stale draft detection (> 7 days inactivity). Explicit user-controlled cleanup with confirmation safeguards. |

---

## 3. TECHNICAL BOUNDARIES & CONSTRAINTS

* **Local-First Isolation:** Local SQLite persistence via SQLDelight only. No remote synchronization engine, no network calls, no cloud provider SDKs.
* **Platform Parity:** Verified execution on Windows Desktop (JVM 21 + `JdbcSqliteDriver`) and Android (SDK 35 + `AndroidSqliteDriver`).
* **Data Integrity & Schema Migration:** Schema upgrades from `v1` to `v2` must preserve existing `team_record` rows via SQLDelight migration `1.sqm`.
* **Hexagonal Architecture:** Domain and Application use cases remain completely independent of Compose, Android, and SQLDelight driver APIs.

---

## 4. EXPLICIT NON-GOALS (BRIEF §10)

* Remote synchronization (Supabase, PowerSync, Turso, Ktor API).
* Cross-device draft synchronization.
* Collaborative multi-user editing.
* Decision Capsule runtime implementation.
* New project or task management domain entities (scheduled for subsequent sprints).