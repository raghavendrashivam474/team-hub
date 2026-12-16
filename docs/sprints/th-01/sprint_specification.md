# TH-01 Sprint Specification — First Manifestation

- **Project:** Team Hub
- **Sprint:** TH-01
- **Sprint Name:** First Manifestation
- **Status:** APPROVED
- **Targets:** Windows Desktop + Android
- **Architecture:** Modular Monolith + Hexagonal Architecture (Ports and Adapters)

---

## 1. Sprint Objective
Build the first executable manifestation of Team Hub for **Windows Desktop** and **Android** from a shared Kotlin Multiplatform foundation.

The application must demonstrate three fundamental capabilities:
1. Creating a team with validated identity attributes.
2. Opening that team's persistent workspace.
3. Persisting team information locally in SQLite (via SQLDelight) across application restarts on each platform independently.

## 2. Functional Scope
- **TH-01-FR-01 (Initial Application State):** Initialize local persistence on launch, inspect whether a team record exists, route to the Welcome screen when empty, or restore the Team Workspace when a team exists.
- **TH-01-FR-02 (Team Creation):** Generate internal Team ID and creation timestamp, require non-blank Team Name (with leading/trailing whitespace normalized), accept optional Description (normalized), provide clear validation feedback, and persist to SQLite before entering the workspace.
- **TH-01-FR-03 (Team Workspace):** Display Team Name, Description (when provided), Team ID / creation metadata, and clearly labelled future domain placeholders without fake functionality.
- **TH-01-FR-04 (Local Persistence):** Use SQLite + SQLDelight behind a `TeamRepository` port. Keep UI and Domain completely decoupled from SQLDelight classes.
- **TH-01-FR-05 (Application Restart):** Persisted team state must survive full process termination and relaunch on both Windows Desktop and Android.

## 3. Explicit Non-Goals
- Ktor backend, PostgreSQL, REST APIs, or WebSockets.
- Cross-device synchronization between Windows and Android local databases.
- Authentication, RBAC, invitations, or member management.
- Rust integration or plugin runtime.
- Functional implementations of Projects, Collaboration, Knowledge, Governance, Finance, Resources, or Continuity modules.

## 4. Technical Baseline
- **Language:** Kotlin `2.1.0` (JVM Toolchain 21)
- **UI Framework:** Compose Multiplatform `1.7.3`
- **Local Persistence:** SQLite + SQLDelight `2.0.2`
- **Android Target:** AGP `8.7.3`, `compileSdk = 35`, `minSdk = 26`, `targetSdk = 35`
- **Build System:** Gradle `8.11.1` (Kotlin DSL + Version Catalog)

## 5. Acceptance Criteria
1. Windows Desktop and Android targets compile and launch cleanly.
2. Domain, Application, and Persistence automated tests pass.
3. Creating a team persists it to SQLite and transitions to the Team Workspace.
4. Closing/force-stopping and relaunching the application restores the created team directly into the Team Workspace on both platforms.
5. All S0 foundation documents and ADRs remain intact.
