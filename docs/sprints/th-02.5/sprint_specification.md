# TH-02.5 Sprint Specification — Multi-Team Workspace Foundation

## 1. Objective
Transform Team Hub from a single-team local application into a multi-team local application with persistent workspace selection, reliable data isolation, and workspace navigation, without disturbing the session continuity, draft recovery, and autosave capabilities delivered in TH-02.

## 2. Problem Statement
In TH-01 and TH-02, Team Hub assumed a single team model (`getTeam()` returning the most recent team). Users could not manage or switch between multiple independent teams on the same installation.

## 3. Functional Requirements
- **MS-01 Multi-Team Persistence:** Database and repository support multiple independent team records with unique IDs.
- **MS-02 Team Listing:** Retrieve all locally available teams deterministically.
- **MS-03 Team Retrieval by ID:** Retrieve a specific team by its `TeamId`.
- **MS-04 Additional Team Creation:** Create new teams without overwriting or replacing existing teams.
- **MS-05 Active-Team Switching:** Switch active workspace in session without wiping unrelated session context.
- **MS-06 Workspace Navigation:** Team selection screen, workspace switcher, and creation entry points.
- **MS-07 Basic Team Identity Editing:** Update team name and description while preserving ID and creation timestamp.
- **MS-08 Session and Draft Continuity:** Preserve TH-02 session restoration and `TEAM_CREATION` draft autosave/recovery.
- **MS-09 Data Isolation:** Operations explicitly identify teams; active workspace displays only its own data.

## 4. Scope & Non-Goals
- **In Scope:** Multi-team persistence, listing, retrieval, switching, editing, workspace navigation, session integration.
- **Out of Scope (Non-Goals):**
  - Projects Domain (reserved for TH-03).
  - Cloud synchronization or remote authentication.
  - Team deletion, archival, or member invitation.
  - Native Rust integration.

## 5. Acceptance Criteria
1. Multiple team records coexist in local SQLite storage.
2. User can view all teams and select an active team.
3. User can create an additional team; newly created team becomes active, existing teams remain intact.
4. User can switch active workspaces from within the workspace view or team picker.
5. User can edit team name and description with domain validation.
6. Restarting the application restores the last active team workspace.
7. Unfinished team creation drafts remain recoverable without mutating active workspace state.
8. Automated test suite passes on Desktop and Android platforms.
