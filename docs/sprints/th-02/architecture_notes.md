
IMPLEMENTED ARCHITECTURE NOTES: TH-02
PROJECT: Team Hub (raghavendrashivam474/team-hub)
SPRINT: TH-02 — Session Continuity & State Restoration

1. HEXAGONAL TOPOLOGY & DATA FLOW
text

                          [ PRESENTATION LAYER ]
          Compose Screens (WelcomeScreen, CreateTeamScreen, TeamWorkspaceScreen)
                      RecoveryBanner | DraftDiffInspectorDialog
                                     |
                                     v
                       TeamHubViewModel (MVI StateFlow)
                         AutosaveCoordinator (Flows)
                                     |
                                     +-------------------------------+
                                     |                               |
                                     v                               v
                        [ APPLICATION USE CASES ]       [ PURE DOMAIN LAYER ]
                        - SaveSessionUseCase            - SessionState
                        - RestoreSessionUseCase         - NavigationDestination
                        - SaveDraftUseCase              - Draft (DraftId, DraftType)
                        - GetDraftUseCase               - DraftStatus, DraftMetadata
                        - ListDraftsUseCase             - DraftComparison (FieldDiff)
                        - DiscardDraftUseCase
                        - CompareDraftUseCase
                        - PurgeStaleDraftsUseCase
                                     |
                                     v
                           [ DRIVEN PORTS ]
                        - TeamRepository (TH-01)
                        - SessionRepository (TH-02)
                        - DraftRepository (TH-02)
                        - IdGenerator, TimeProvider
                                     |
                                     v
                        [ PERSISTENCE ADAPTERS ]
                        - SqlDelightTeamRepository
                        - SqlDelightSessionRepository
                        - SqlDelightDraftRepository
                                     |
                                     v
                          [ SQLITE + SQLDELIGHT ]
                   team_record | session_record | draft_record
2. DATABASE SCHEMA EVOLUTION (v1 -> v2)
SQLDelight schema extension in TeamHubDatabase.sq and migration 1.sqm:

SQL

-- Table: session_record (Single row storing active context)
CREATE TABLE session_record (
    id TEXT NOT NULL PRIMARY KEY,
    active_team_id TEXT,
    last_destination TEXT NOT NULL,
    screen_context_json TEXT,
    updated_at_epoch_millis INTEGER NOT NULL
);

-- Table: draft_record (Isolated storage for unfinished input)
CREATE TABLE draft_record (
    id TEXT NOT NULL PRIMARY KEY,
    draft_type TEXT NOT NULL,
    associated_record_id TEXT,
    payload_json TEXT NOT NULL,
    status TEXT NOT NULL,
    created_at_epoch_millis INTEGER NOT NULL,
    updated_at_epoch_millis INTEGER NOT NULL
);