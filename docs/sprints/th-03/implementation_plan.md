# TH-03 Implementation Plan — Phase Breakdown

## Phase 1 — Specification & Architecture Design (Complete)
- [x] Author ADR-009
- [x] Author sprint specification, architecture notes, and implementation plan
- [x] Commit documentation baseline

## Phase 2 — Domain Layer Foundation
- [ ] Implement `ProjectId`, `ProjectName`, `ProjectDescription`, `ProjectStatus`, `Project`
- [ ] Update `IdGenerator` port and implementations (`UuidIdGenerator`, `FakeIdGenerator`)
- [ ] Declare `ProjectRepository` port and `ProjectPersistenceException`
- [ ] Unit tests for domain entities, invariants, and lifecycle transitions

## Phase 3 — Persistence Layer Foundation
- [ ] Create `2.sqm` SQLDelight migration script for schema v3
- [ ] Append project table and scoped queries to `TeamHubDatabase.sq`
- [ ] Enable explicit SQLite foreign key enforcement in Desktop and Android driver factories
- [ ] Implement `SqlDelightProjectRepository` with `Dispatchers.IO` and exception wrapping
- [ ] Integration tests: CRUD, two-team isolation, foreign key enforcement, v1->v2->v3 & v2->v3 migrations

## Phase 4 — Application Layer Use Cases
- [ ] Implement active team context resolver
- [ ] Implement `CreateProjectUseCase`, `ListProjectsUseCase`, `GetProjectByIdUseCase`
- [ ] Implement `UpdateProjectUseCase`, `ArchiveProjectUseCase`, `RestoreProjectUseCase`
- [ ] Application use-case tests covering all result variants and isolation boundaries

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