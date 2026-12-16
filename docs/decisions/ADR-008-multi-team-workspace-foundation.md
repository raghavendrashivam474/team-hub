# ADR-008: Multi-Team Workspace Foundation, Schema Continuity, and Responsive Layout

## Status
Accepted

## Date
2026-12-16

## Decision Owner
Team Hub Architecture

## Context
In TH-01 and TH-02, Team Hub established the first executable team workspace, session continuity, and draft autosave/recovery. The application operated around an implicit single-team model where `getTeam()` returned the most recently created team record.

To prepare for TH-03 (Projects Domain) and allow users to manage independent teams within the same local installation, Team Hub required:
1. Multi-team persistence where creating Team B does not overwrite or mutate Team A.
2. Deterministic team listing and retrieval by ID.
3. Active workspace switching persisted across application restarts.
4. Basic team identity editing (name and description) preserving immutable IDs and timestamps.
5. Absolute backward compatibility with TH-01 and TH-02 data without data loss or breaking changes to existing session or draft structures.
6. Consistent cross-platform presentation across Windows Desktop and Android Mobile portrait displays.

## Decision
1. **Schema Reuse Without Migration:**
   Inspection of `team_record` in SQLDelight (`TeamHubDatabase.sq`) verified that the table was defined as `(id TEXT NOT NULL PRIMARY KEY, name TEXT NOT NULL, description TEXT, created_at_epoch_millis INTEGER NOT NULL)`. No row limit or singleton constraints existed at the database level. Therefore, schema v2 remains intact without requiring a schema migration (`2.sqm`). We appended `selectAllTeams`, `selectTeamById`, and `updateTeam` queries to the existing specification.

2. **Repository Contract Evolution:**
   `TeamRepository` was extended with:
   - `getAllTeams(): List<Team>`
   - `getTeamById(id: TeamId): Team?`
   - `updateTeam(team: Team)`
   The legacy `getTeam(): Team?` method is preserved as a safe fallback for backward compatibility.

3. **Session and Draft Isolation:**
   `SessionState.activeTeamId` remains the authoritative source of truth for the active workspace. Switching active workspaces uses `SwitchActiveTeamUseCase` to update `activeTeamId` and timestamp while preserving any unrelated screen context. Draft creation for new teams (`DraftType.TEAM_CREATION`) remains decoupled from the active workspace session until committed.

4. **Navigation Destination:**
   Added `TEAM_SELECTION` to `NavigationDestination` and `TeamHubState.TeamSelection` to provide a dedicated team picker and entry point for creating additional teams.

5. **Responsive Presentation:**
   Used `FlowRow` and adaptive vertical scrolling in `TeamWorkspaceScreen` to ensure top-bar controls, active indicators, team card metadata, and product domain placeholders adapt seamlessly to both wide Desktop windows and narrow Android Mobile screens.

## Consequences
- **Positive:** Zero data migration risk; existing databases upgraded from TH-01/TH-02 seamlessly support multiple teams.
- **Positive:** Fully preserves autosave, draft recovery, and session continuity mechanisms.
- **Positive:** Established a clean, team-scoped foundation for TH-03 project associations.
- **Positive:** Native responsive UI rendering across Desktop and Android targets.
