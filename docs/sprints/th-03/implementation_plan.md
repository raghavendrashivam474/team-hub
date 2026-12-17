# TH-03 Implementation Plan — Phase Breakdown

## Phase 1 — Specification & Architecture Design (Complete)
- [x] Author ADR-009
- [x] Author sprint specification, architecture notes, and implementation plan
- [x] Commit documentation baseline

## Phase 2 — Domain Layer Foundation (Complete)
- [x] Implement `ProjectId`, `ProjectName`, `ProjectDescription`, `ProjectStatus`, `Project`
- [x] Update `IdGenerator` port and implementations (`UuidIdGenerator`, `FakeIdGenerator`)
- [x] Declare `ProjectRepository` port and `ProjectPersistenceException`
- [x] Unit tests for domain entities, invariants, and lifecycle transitions

## Phase 3 — Persistence Layer Foundation (Complete)
- [x] Create `2.sqm` SQLDelight migration script for schema v3
- [x] Append project table and scoped queries to `TeamHubDatabase.sq`
- [x] Enable explicit SQLite foreign key enforcement in Desktop and Android driver factories
- [x] Implement `SqlDelightProjectRepository` with `Dispatchers.IO` and exception wrapping
- [x] Integration tests: CRUD, two-team isolation, foreign key enforcement, v1->v2->v3 & v2->v3 migrations

## Phase 4 — Application Layer Use Cases (In Progress)
- [x] Chunk 1: Implement `CreateProjectUseCase` with authoritative active-team context and unit tests
- [ ] Chunk 2: Implement `ListProjectsUseCase` (active & archived scoped query) and unit tests
- [ ] Chunk 3: Implement `GetProjectByIdUseCase` (cross-team isolation validation) and unit tests
- [ ] Chunk 4: Implement `UpdateProjectUseCase`, `ArchiveProjectUseCase`, `RestoreProjectUseCase` and unit tests

## Phase 5 — Presentation & Workspace Integration
- [ ] Declare `WorkspaceRoute` and update `TeamHubState.Workspace`
- [ ] Create `CreateProjectDialog`, `ProjectDirectoryView`, `ProjectOverviewView`, `ProjectEditScreen`
- [ ] Update `TeamWorkspaceScreen` with Minimal Home and Workspace Landing integration
- [ ] Implement ViewModel project operations and state handlers
- [ ] ViewModel unit tests covering project lifecycle and team switching

## Phase 6 — Integration & Regression Verification
- [ ] Execute full desktop test suite (`./gradlew desktopTest`)
- [ ] Verify Android compilation (`./gradlew assembleDebug`)
- [ ] Verify full restart persistence and multi-team isolation manually/automated

## Phase 7 — Verification & Completion Documentation
- [ ] Author `verification_report.md` with complete test and build logs
- [ ] Author `sprint_completion_report.md` and `post_completion_report.md`
