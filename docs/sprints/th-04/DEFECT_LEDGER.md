# TH-04 — Defect Ledger

**Milestone:** TH-04 — Team Knowledge & Continuity Foundation  
**Branch:** `feat/th-04-team-knowledge`  
**Standard:** Continuous Defect Logging & Traceability  

| Defect ID | Stage | Severity | Summary | Component / Target | Status | RLA Ref |
|---|---|---|---|---|---|---|
| `DF-TH04-001` | Stage 1 | High (Build Blocker) | `Class 'UuidIdGenerator' is not abstract and does not implement abstract member 'newKnowledgeEntryId'` | `SystemAdapters.kt` | **RESOLVED** | `RLA-TH04-001` |

---

## Defect Details

### `DF-TH04-001`: UuidIdGenerator Missing Abstract Method Implementation
- **Logged:** Stage 1 (Domain & Port Setup)
- **Symptom:** Gradle task `:composeApp:compileKotlinDesktop` failed with compiler error: `Class 'UuidIdGenerator' is not abstract and does not implement abstract member 'newKnowledgeEntryId'`.
- **Root Cause:** Script regex in Block 10 attempted to anchor on `ProjectId(uuid())` instead of the actual codebase string `ProjectId("project-${Uuid.random()}")`. The substitution quietly failed to match, leaving the new method unwritten.
- **Resolution:** Replaced the file content cleanly with the complete, explicit definition of `UuidIdGenerator` implementing `newKnowledgeEntryId(): KnowledgeEntryId`.
- **Status:** **RESOLVED** (Verified by `:composeApp:desktopTest` 100% green).

### DF-TH04-002: DatabaseSchemaMigrationTest Multi-Statement driver.execute() Failure
- **Stage**: Stage 2 (Persistence & Database Migration)
- **Component**: DatabaseSchemaMigrationTest.kt
- **Symptom**: SQLiteException: [SQLITE_ERROR] SQL error or missing database (no such table: project_record) in migratesV3DatabaseToV4PreservingAllRecordsAndEnablingKnowledgeDomain.
- **Root Cause**: In DatabaseSchemaMigrationTest.kt, the v3 schema fixture combined multiple CREATE TABLE and CREATE INDEX DDL statements into a single raw multi-line string passed to driver.execute(null, sql, 0). The SQLite JDBC driver only parses and executes the first SQL statement in a multi-statement block, leaving subsequent tables (session_record, draft_record, project_record) uncreated.
- **Resolution**: Split schema setup DDL statements into distinct, single-statement driver.execute(...) invocations, and ensure migration tests cover v1->v4, v2->v4, and v3->v4 paths.
- **Status**: Resolved

| DF-TH04-003 | Stage 2 | Medium (Compilation Failure) | DatabaseSchemaMigrationTest.kt API signature and constructor mismatches | DatabaseSchemaMigrationTest.kt | **RESOLVED** | RLA-TH04-003 |
| DF-TH04-004 | Stage 4 | Medium (Compilation Failure) | Unresolved reference knowledgeRepository in Main.kt and non-exhaustive when in TeamWorkspaceScreen.kt | Main.kt, TeamWorkspaceScreen.kt | **RESOLVED** | RLA-TH04-004 |
| DF-TH04-005 | Stage 4 | Low (Compilation Failure) | Nullable receiver access on entry.category.name in Knowledge UI views | KnowledgeDirectoryView.kt, KnowledgeEntryDetailView.kt | **RESOLVED** | RLA-TH04-005 |

### DF-TH04-003: DatabaseSchemaMigrationTest API Signature and Domain Factory Mismatch
- **Logged:** Stage 2 (Persistence & Database Migration)
- **Symptom:** Gradle task :composeApp:compileTestKotlinDesktop failed with multiple compilation errors:
  - Unresolved reference 'Session', Unresolved reference 'SessionDraft', Unresolved reference 'save', Unresolved reference 'listByTeam'
  - Cannot access 'constructor(value: String): ProjectName': it is private in 'com/teamhub/domain/ProjectName'
  - Cannot access 'constructor(value: String): KnowledgeTitle': it is private in 'com/teamhub/domain/KnowledgeTitle'
- **Root Cause:** While fixing DF-TH04-002 (multi-statement DDL execution), the rewritten test fixture used assumed generic method names (save, indById, listByTeam) and attempted direct constructor invocations on domain value classes (ProjectName("..."), KnowledgeTitle("...")) whose constructors are private and require companion factory methods (ProjectName.from("...")!!, KnowledgeTitle.from("...")!!). Furthermore, the codebase uses createProject, getProjectById, createEntry, getEntriesByTeam on the repository ports rather than generic save/listByTeam.
- **Resolution:** Inspected HEAD:composeApp/src/desktopTest/kotlin/com/teamhub/adapters/persistence/DatabaseSchemaMigrationTest.kt and domain entity factory signatures; refactored all test methods to use exact repository port methods (createTeam, saveSession, saveDraft, createProject, createEntry) and domain factory methods (.from(...)!!), matching the proven DesktopDatabaseDriverFactory integration pattern.
- **Status:** **RESOLVED** (Verified by :composeApp:desktopTest 100% green).


### DF-TH04-004: Main.kt Missing knowledgeRepository & TeamWorkspaceScreen Non-Exhaustive When
- **Logged:** Stage 4 (Presentation & UI Shell Integration)
- **Symptom:** Gradle task :composeApp:desktopTest failed with:
  1. Main.kt:84:105: Unresolved reference knowledgeRepository.
  2. TeamWorkspaceScreen.kt:212:12: 'when' expression must be exhaustive: missing branches for WorkspaceRoute.KnowledgeDirectory, WorkspaceRoute.KnowledgeEntryEdit, WorkspaceRoute.KnowledgeEntryView.
- **Root Cause:** Regex substitution in Block 63 failed to match SqlDelightProjectRepository(database) because unescaped parentheses in PowerShell regex prevented al knowledgeRepository insertion. Simultaneously, new WorkspaceRoute branches were introduced in WorkspaceRoute.kt before their corresponding composable render branches were implemented in TeamWorkspaceScreen.kt.
- **Resolution:** Added al knowledgeRepository = SqlDelightKnowledgeRepository(database) cleanly into Main.kt, separated joined lines, and implemented knowledge view routes in TeamWorkspaceScreen.kt with dedicated composable screens.
- **Status:** **RESOLVED**

### DF-TH04-005: Nullable Category Receiver Access in Knowledge Views
- **Logged:** Stage 4 (Presentation UI Views)
- **Symptom:** Gradle task :composeApp:compileKotlinDesktop failed with:
  - KnowledgeDirectoryView.kt:194:61 Only safe (?.) or non-null asserted (!!.) calls are allowed on a nullable receiver of type 'KnowledgeCategory?'.
  - KnowledgeEntryDetailView.kt:92:49 Only safe (?.) or non-null asserted (!!.) calls are allowed on a nullable receiver of type 'KnowledgeCategory?'.
- **Root Cause:** In domain model KnowledgeEntry, category is nullable (KnowledgeCategory?). The UI composables directly called .name on entry.category without null safety.
- **Resolution:** Render the category badge with entry.category?.name ?: "GENERAL" in both views.
- **Status:** **RESOLVED**