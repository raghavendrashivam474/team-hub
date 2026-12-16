# TH-02.5 Architecture Notes — Multi-Team Workspace Foundation

## 1. Schema & Migration Decision
Inspection of `composeApp/src/commonMain/sqldelight/com/teamhub/db/TeamHubDatabase.sq` confirmed that `team_record` has been keyed by `id TEXT NOT NULL PRIMARY KEY` since TH-01. No unique constraint on row count exists. The single-team behavior was enforced strictly at query level (`selectCurrentTeam ... LIMIT 1`) and use-case level.
- **Decision:** Do not create a database schema migration. Keep schema at v2 and append queries to `TeamHubDatabase.sq`. Existing data remains 100% compatible.

## 2. Domain & Ports Layer
- `TeamRepository` is evolved with explicit multi-team methods:
  - `createTeam(team: Team)`
  - `getAllTeams(): List<Team>`
  - `getTeamById(id: TeamId): Team?`
  - `updateTeam(team: Team)`
  - `getTeam(): Team?` retained for legacy / single-query fallback.

## 3. Application Use Cases
- `ListTeamsUseCase`: Queries repository for all teams ordered by creation timestamp.
- `GetTeamByIdUseCase`: Queries specific team by `TeamId`.
- `UpdateTeamUseCase`: Validates updated name with `TeamName.from` and updates description using `TeamDescription.fromNullable`, preserving original `id` and `createdAtEpochMillis`.
- `SwitchActiveTeamUseCase`: Verifies target team exists and updates `SessionState.activeTeamId` while preserving existing `screenContextJson` and updating timestamp.
- `RestoreSessionUseCase`: Respects `activeTeamId`, verifies team existence, and falls back to `TEAM_SELECTION` or `WELCOME` if missing.

## 4. Session & Draft Continuity
- `SessionState.activeTeamId` is the single source of truth for the active workspace.
- `DraftType.TEAM_CREATION` drafts are decoupled from active session switching: creating a new team leaves the currently active team untouched until submission.
