# TH-03 Sprint Specification — Projects Domain & Team-Scoped Data Isolation

## 1. Objective
Introduce the Projects domain as a first-class, team-owned entity in Team Hub. Deliver persistent, team-scoped project management with absolute data isolation across domain, application, persistence, and presentation layers, while fully preserving multi-team workspace management, session restoration, draft recovery, and cross-platform desktop/mobile support.

## 2. Problem Statement
In TH-02.5, Team Hub established multiple independent team workspaces. However, teams cannot yet create, organize, or manage projects within their workspaces. Users need to create projects, list active and archived projects, view project overviews, edit project details, and archive/restore projects without cross-team data leakage.

## 3. Functional Requirements

- **FR-01 Project Creation:** Users can create projects within the active team workspace with a required name (1–50 characters) and optional description (max 500 characters). Projects start in `ACTIVE` status with system-minted `ProjectId` and timestamps.
- **FR-02 Team-Scoped Listing:** Users can view projects belonging exclusively to the active team. Default view displays active projects; archived projects are accessible via a separate view/filter. Projects are ordered newest first.
- **FR-03 Scoped Project Retrieval:** Users can retrieve an individual project by ID under the active team context. Projects belonging to another team must not be returned.
- **FR-04 Project Editing:** Users can edit project name and description via a dedicated screen. Project ID, owning Team ID, and creation timestamp remain immutable. `updatedAtEpochMillis` updates on success.
- **FR-05 Project Archiving:** Users can archive active projects (`ACTIVE -> ARCHIVED`). Archived projects are preserved in persistence and hidden from the active directory.
- **FR-06 Project Restoration:** Users can restore archived projects (`ARCHIVED -> ACTIVE`) under the same owning team.
- **FR-07 Data Isolation Invariant:** Every project operation authoritatively resolves active-team context from session storage. Cross-team access returns a controlled `NotFound` result.
- **FR-08 Foreign Key Enforcement:** The database schema enforces `team_id REFERENCES team_record(id) ON DELETE RESTRICT` on Windows Desktop and Android.
- **FR-09 Workspace Navigation Integration:** Navigation provides distinct Minimal Home Screen, Workspace Landing, Project Directory, Project Overview, and Dedicated Project Edit screens.

## 4. Scope & Non-Goals

- **In Scope:** Project aggregate, value classes, team-scoped persistence, schema v3 migration, active-team validation, project use cases, directory UI, create dialog, overview UI, edit screen, multiplatform tests.
- **Out of Scope (Non-Goals):**
  - Many-to-many team-project sharing (reserved for future sprints).
  - Project organization hierarchies (folders, categories, tags).
  - Project-specific draft recovery system (simple modal creation satisfies TH-03).
  - Permanent project deletion.
  - Project-level capabilities (tasks, knowledge, decisions, finances).
  - Cloud sync or remote authentication.

## 5. Acceptance Criteria

1. Projects are persisted in SQLite and survive application restarts.
2. Projects created under Team Alpha never appear under Team Beta.
3. Attempting to retrieve or update Team Alpha's project while Team Beta is active fails with `NotFound`.
4. Schema migration v2 -> v3 and v1 -> v2 -> v3 preserve all existing team, session, and draft data.
5. Attempting to insert an orphan project with an unknown `team_id` is rejected by SQLite foreign-key constraints on Desktop and Android.
6. User can create, list (active/archived), view, edit, archive, and restore projects seamlessly.
7. Minimal Home Screen and Workspace Landing remain distinct navigation routes.
8. Switching active teams resets workspace route to Home and clears previous project state.
9. All 111 baseline tests plus new domain, persistence, application, and presentation tests pass.