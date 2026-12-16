# TH-02.5 Implementation Plan — Multi-Team Workspace Foundation

## 1. Assessment
- **Schema:** `team_record` table in `TeamHubDatabase.sq` has `id TEXT NOT NULL PRIMARY KEY` without single-row constraints. No SQLDelight migration (e.g., `2.sqm`) is needed.
- **Queries:** Need `selectAllTeams`, `selectTeamById`, and `updateTeam` queries.
- **Repository:** Extend `TeamRepository` with `getAllTeams()`, `getTeamById()`, and `updateTeam()`.
- **Use Cases:** Add `ListTeamsUseCase`, `GetTeamByIdUseCase`, `UpdateTeamUseCase`, `SwitchActiveTeamUseCase`, and evolve `RestoreSessionUseCase`.
- **Presentation:** Add `TEAM_SELECTION` to `NavigationDestination` and `TeamHubState.TeamSelection`. Add workspace switcher in `TeamWorkspaceScreen` and create `TeamSelectionScreen`.

## 2. Implementation Sequence
1. **Persistence & Port Layer:** Add queries to `TeamHubDatabase.sq`, update `TeamRepository` port, `SqlDelightTeamRepository`, and `Fakes.kt`.
2. **Application Layer:** Implement new use cases and update `RestoreSessionUseCase`.
3. **Presentation Layer:** Update `TeamHubState`, `TeamHubViewModel`, `TeamSelectionScreen`, `TeamWorkspaceScreen`, and `App.kt`.
4. **Wiring:** Update desktop `Main.kt` and android `MainActivity.kt`.
5. **Testing:** Unit tests for use cases, persistence tests for multi-team queries, ViewModel presentation tests, and migration/restart integration tests.
6. **Verification & Delivery:** Execute full test suite, verify compilation, generate reports, and commit.
