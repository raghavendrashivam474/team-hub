# TH-04 — Implementation Specification

**Milestone:** TH-04 — Team Knowledge & Continuity Foundation  
**Version:** 1.0.0  

---

## 1. Domain Specification

### 1.1 Value Objects
- `KnowledgeEntryId`: `@JvmInline value class KnowledgeEntryId(val value: String)` (non-blank).
- `KnowledgeTitle`: Value object with trimming, non-blank check, max length 120 chars.
- `KnowledgeContent`: Value object with trimming, non-blank check, max length 20,000 chars.
- `KnowledgeCategory`: Enum with entries `GENERAL`, `TECHNICAL`, `DECISION`, `PROCESS`, `REFERENCE`.

### 1.2 Entity
```kotlin
data class KnowledgeEntry(
    val id: KnowledgeEntryId,
    val teamId: TeamId,
    val title: KnowledgeTitle,
    val content: KnowledgeContent,
    val category: KnowledgeCategory?,
    val createdAtEpochMillis: Long,
    val updatedAtEpochMillis: Long,
)

```

**Invariants & Transformations:**

* `updated(title, content, category, updatedAtEpochMillis)` creates a new immutable instance preserving `id`, `teamId`, and `createdAtEpochMillis`.

---

## 2. Persistence Specification

### 2.1 Migration (`3.sqm`)

```sql
CREATE TABLE knowledge_entry_record (
    id TEXT NOT NULL PRIMARY KEY,
    team_id TEXT NOT NULL,
    title TEXT NOT NULL,
    content TEXT NOT NULL,
    category TEXT,
    created_at_epoch_millis INTEGER NOT NULL,
    updated_at_epoch_millis INTEGER NOT NULL,
    FOREIGN KEY (team_id) REFERENCES team_record(id) ON DELETE RESTRICT
);

CREATE INDEX knowledge_entry_record_team_updated
    ON knowledge_entry_record(team_id, updated_at_epoch_millis DESC);

CREATE INDEX knowledge_entry_record_team_category
    ON knowledge_entry_record(team_id, category, updated_at_epoch_millis DESC);

```

### 2.2 Port Contract

`KnowledgeRepository`:

* `createEntry(entry: KnowledgeEntry)`
* `getEntryById(teamId: TeamId, entryId: KnowledgeEntryId): KnowledgeEntry?`
* `getEntriesByTeam(teamId: TeamId, category: KnowledgeCategory? = null): List<KnowledgeEntry>`
* `updateEntry(entry: KnowledgeEntry)`
* `deleteEntry(teamId: TeamId, entryId: KnowledgeEntryId): Boolean`
* `searchEntries(teamId: TeamId, query: String, category: KnowledgeCategory? = null): List<KnowledgeEntry>`

---

## 3. Application Use Cases

* `CreateKnowledgeEntryUseCase(sessionRepository, teamRepository, knowledgeRepository, idGenerator, timeProvider)`
* `ListKnowledgeEntriesUseCase(sessionRepository, teamRepository, knowledgeRepository)`
* `GetKnowledgeEntryByIdUseCase(sessionRepository, teamRepository, knowledgeRepository)`
* `UpdateKnowledgeEntryUseCase(sessionRepository, teamRepository, knowledgeRepository, timeProvider)`
* `DeleteKnowledgeEntryUseCase(sessionRepository, teamRepository, knowledgeRepository)`
* `SearchKnowledgeEntriesUseCase(sessionRepository, teamRepository, knowledgeRepository)`

---

## 4. Presentation & Shell Integration

* Add `WorkspaceRoute.KnowledgeDirectory`, `WorkspaceRoute.KnowledgeEntryView`, `WorkspaceRoute.KnowledgeEntryEdit`.
* Update `ContextualNavPanel` to include Knowledge navigation item.
* Implement responsive UI components:
* `KnowledgeDirectoryView`: List of entries, search bar, category filter chip group, empty state, "+ New Entry" button.
* `KnowledgeEntryDetailView`: Full read view, category tag, metadata (created/updated), Edit button, Delete button with confirmation dialog.
* `KnowledgeEntryEditorView`: Form with title input, content multiline text area, category dropdown, validation hints, Save/Cancel actions.


* Update `TeamHubViewModel` and wire in `Main.kt` (Desktop) and `MainActivity.kt` (Android).