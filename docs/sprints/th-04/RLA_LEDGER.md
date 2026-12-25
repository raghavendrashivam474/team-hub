# TH-04 — Reasoning, Learning & Action (RLA) Ledger

**Milestone:** TH-04 — Team Knowledge & Continuity Foundation  
**Branch:** `feat/th-04-team-knowledge`  
**Purpose:** Technical audit trail documenting problem hypotheses, failed attempts, root causes, final fixes, and preventative rules.

---

## `RLA-TH04-001`: Script-Level Regex Mutation vs. Exact File Replacement

### 1. Context & Associated Defect
- **Defect Ref:** `DF-TH04-001`
- **Component:** `composeApp/src/commonMain/kotlin/com/teamhub/adapters/system/SystemAdapters.kt`
- **Objective:** Implement the newly declared `IdGenerator.newKnowledgeEntryId(): KnowledgeEntryId` port method inside `UuidIdGenerator`.

### 2. What Was Tried & Why It Failed
- **Attempt 1:** In PowerShell Block 10, a regex string replacement was executed:
  ```powershell
  $systemAdaptersContent -replace "(\s+override fun newProjectId\(\): ProjectId = ProjectId\(uuid\(\)\))", "`$1`n$methodToAdd"

```

**Why Attempt 1 Failed:** The actual implementation of `UuidIdGenerator.newProjectId()` in `SystemAdapters.kt` was:

```kotlin
@OptIn(ExperimentalUuidApi::class)
override fun newProjectId(): ProjectId = ProjectId("project-${Uuid.random()}")

```

The regex assumed a helper function `uuid()` rather than the real expression `"project-${Uuid.random()}"`. Because the regex anchor did not match, `$systemAdaptersContent` remained unchanged, resulting in a Kotlin compilation error.

### 3. What Worked & Why

* **Attempt 2 (Final Resolution):** In Block 10.1, instead of fragile partial regex patching, we applied an exact, fully declared content replacement for `SystemAdapters.kt` with explicit imports and annotations.
* **Why It Succeeded:** Guarantees zero ambiguity in generated AST and formatting, eliminating regex mismatch risk.

### 4. Architectural Learning & Prevention Rule

* **Rule for Future Script Blocks:**
* For small-to-medium files (adapters, fakes, use cases, domain entities), prefer full-file atomic writes (`Set-Content` with complete source) over loose regex matching.
* For large files that cannot be rewritten wholesale, read the file first (`Get-Content`), verify the exact anchor string, and validate after writing.
### RLA-TH04-002: SQLite JDBC Multi-Statement Execution Semantics in Migration Test Fixtures
- **Context**: Testing SQLDelight schema migration from version 3 to version 4 (3.sqm).
- **Hypothesis**: The test fixture created a version 3 database by passing a concatenated DDL block to driver.execute().
- **Observation / Failure**: The test failed with 
o such table: project_record. Inspecting generated SQLDelight code revealed that SQLDelight generates individual driver.execute() calls for every single CREATE TABLE and CREATE INDEX statement, whereas our test fixture called driver.execute() once with 5 DDL statements. SQLite JDBC silently ignored statements after the first semicolon.
- **Learning**: SqlDriver.execute() in sqlite-jdbc does not execute batched/semicolon-delimited DDL scripts in a single call. Every DDL statement in test fixtures must be executed independently.
- **Action**: Created a helper extension SqlDriver.executeStatements(vararg statements: String) in DatabaseSchemaMigrationTest.kt to ensure each statement is executed in its own driver.execute() call, and maintained test coverage across all historical migration hops (v1->v4, v2->v4, v3->v4).

---

## [RLA-TH04-003] Intermediate Compilation Error from Speculative Repository & Domain API Signatures

### 1. Context
During the fix for DF-TH04-002 in DatabaseSchemaMigrationTest.kt, test setup code had to be reconstructed to verify that pre-migration data survived and post-migration operations succeeded across v1->v4, v2->v4, and v3->v4 migrations.

### 2. What Was Attempted & Why It Failed
* **Attempt 1:** In Block 14, migration test cases were authored using generic Spring/CRUD conventions (e.g. 
epo.save(entity), 
epo.listByTeam(teamId), ProjectName("name"), KnowledgeTitle("title")).
* **Why It Failed:** 
  1. TeamHub's hexagonal architecture strictly encapsulates domain value classes: ProjectName, KnowledgeTitle, KnowledgeContent have private constructors with validation enforced via .from(rawString). Direct constructor calls fail at compile time.
  2. The driven repository ports use domain-specific verbs (createProject, getProjectsByTeam, createEntry, getEntriesByTeam) rather than generic save/list.
  3. The test referenced non-existent domain classes (Session, SessionDraft) instead of TeamHub's actual domain models (SessionState, Draft).

### 3. What Worked & Why
* **Attempt 2 (Block 19):** Checked git show HEAD:composeApp/.../DatabaseSchemaMigrationTest.kt and verified existing port definitions. Updated the test to use DesktopDatabaseDriverFactory, TeamName.from(...)!!, ProjectName.from(...)!!, KnowledgeTitle.from(...)!!, KnowledgeContent.from(...)!!, and authentic repository port calls (createTeam, saveSession, saveDraft, createProject, createEntry).
* **Why It Succeeded:** Conformed exactly to TeamHub's domain invariants and repository contracts, passing compilation and executing the full migration lifecycle across all schema versions successfully.

### 4. Architectural Learning & Prevention Rule
* **Rule for Future Script Blocks:**
  * Never invent or guess repository method names or domain constructors in test fixtures.
  * Always inspect existing test files (*Test.kt) or domain interfaces (*Repository.kt) to confirm exact method names, factory methods (.from(...)), and parameter signatures before writing integration tests.

---

## RLA-TH04-004: Shell Wiring Verification & Exhaustive Sealed Route Contracts

### 1. Context & Associated Defect
- **Defect Ref:** DF-TH04-004
- **Component:** `composeApp/src/desktopMain/kotlin/com/teamhub/Main.kt`, `composeApp/src/commonMain/kotlin/com/teamhub/presentation/TeamWorkspaceScreen.kt`
- **Objective:** Complete dependency wiring in desktop/android entry points and implement presentation screens for team knowledge domain.

### 2. What Was Tried & Why It Failed
- **Attempt 1:** In Block 63, regex substitution was used to inject `knowledgeRepository` right after `projectRepository`:
  ```powershell
  -replace "val projectRepository = SqlDelightProjectRepository\(database\)", ...

```

Unescaped parentheses in PowerShell regex prevented matching, causing the variable declaration to be omitted while use cases referencing it were inserted.
Furthermore, `WorkspaceRoute.kt` added 3 new sealed variants (`KnowledgeDirectory`, `KnowledgeEntryView`, `KnowledgeEntryEdit`), triggering Kotlin's exhaustive sealed class check in `TeamWorkspaceScreen.kt` before view components were wired.

### 3. What Worked & Why

* **Attempt 2 (Final Resolution):** Cleanly inserted `val knowledgeRepository = SqlDelightKnowledgeRepository(database)` in `Main.kt` and `MainActivity.kt`. Separated any joined lines. Implemented `KnowledgeDirectoryView`, `KnowledgeEntryDetailView`, `KnowledgeEntryEditorDialog`, and `DeleteKnowledgeDialog` and wired them exhaustively into `TeamWorkspaceScreen.kt` and `ContextualNavPanel.kt`.

### 4. Architectural Learning & Prevention Rule

* When extending sealed hierarchy classes representing navigation routes (`WorkspaceRoute`), implement the corresponding view branches in consumer screens in the same atomic change to preserve buildability.
* Always check that repository instantiations exist before use case definitions.
---

## RLA-TH04-005: Nullable Domain Aggregate Fields in Presentation Components

### 1. Context & Associated Defect
- **Defect Ref:** DF-TH04-005
- **Component:** KnowledgeDirectoryView.kt, KnowledgeEntryDetailView.kt
- **Objective:** Render knowledge entry cards and detail view displaying category information safely.

### 2. What Was Tried & Why It Failed
- Direct invocation entry.category.name in Compose cards failed compilation because KnowledgeEntry.category is modeled as KnowledgeCategory? to support uncategorized entries.

### 3. What Worked & Why
- Used Elvis operator fallback: entry.category?.name ?: "GENERAL". This satisfies Kotlin's null safety guarantees while providing a clear UI label for uncategorized entries.

### 4. Architectural Learning & Prevention Rule
- Always inspect the domain aggregate's nullability invariants when binding domain entities to UI composables.
