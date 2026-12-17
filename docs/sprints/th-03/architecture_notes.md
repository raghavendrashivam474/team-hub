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