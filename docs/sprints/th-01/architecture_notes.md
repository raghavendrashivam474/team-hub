# TH-01 Architecture Notes — First Manifestation

- **Sprint:** TH-01 — First Manifestation
- **Status:** APPROVED & IMPLEMENTED
- **Repository:** `raghavendrashivam474/team-hub`
- **Branch:** `feat/th-01-first-manifestation`

---

## 1. Actual Implemented Structure

In accordance with Section 8 of the TH-01 Implementation Brief, Team Hub avoids premature multi-project build fragmentation by implementing a focused multiplatform module (`:composeApp`) with strict Hexagonal internal package boundaries:

```text
composeApp/
├── src/
│   ├── commonMain/
│   │   ├── kotlin/com/teamhub/
│   │   │   ├── domain/                  # Pure Kotlin domain models (Team, TeamId, TeamName, TeamDescription)
│   │   │   ├── ports/                   # Driven adapter contracts (TeamRepository, IdGenerator, TimeProvider)
│   │   │   ├── application/             # Use cases (CreateTeamUseCase, GetCurrentTeamUseCase)
│   │   │   ├── adapters/
│   │   │   │   ├── persistence/         # SQLDelight TeamRepository implementation & driver interface
│   │   │   │   └── system/              # SystemTimeProvider, UuidTeamIdGenerator
│   │   │   └── presentation/            # Compose Multiplatform UI, ViewModel, MVI state, screens
│   │   └── sqldelight/com/teamhub/db/
│   │       └── TeamHubDatabase.sq       # SQLite table schema & queries
│   ├── desktopMain/kotlin/com/teamhub/
│   │   ├── Main.kt                      # Windows Desktop application entry point & DI wire-up
│   │   └── adapters/persistence/        # DesktopDatabaseDriverFactory (JdbcSqliteDriver + PRAGMA user_version)
│   ├── desktopTest/kotlin/com/teamhub/
│   │   └── adapters/persistence/        # Real file-backed SQLite persistence & restart integration tests
│   ├── androidMain/
│   │   ├── AndroidManifest.xml          # Android manifest
│   │   └── kotlin/com/teamhub/
│   │       ├── MainActivity.kt          # Android Activity entry point & DI wire-up
│   │       └── adapters/persistence/    # AndroidDatabaseDriverFactory (AndroidSqliteDriver)
│   └── commonTest/kotlin/com/teamhub/
│       ├── domain/                      # Team, TeamName, TeamDescription unit tests
│       ├── application/                 # CreateTeamUseCase, GetCurrentTeamUseCase unit tests
│       ├── presentation/                # TeamHubViewModel state machine unit tests
│       └── testing/                     # Test fakes (FakeTeamRepository, FakeIdGenerator, FakeTimeProvider)

```

---

## 2. Package Responsibilities & Dependency Direction

The Hexagonal dependency rule is strictly maintained:

$$\text{Presentation} \longrightarrow \text{Application} \longrightarrow \text{Ports} \longleftarrow \text{Persistence Adapter}$$

$$\text{Application} \longrightarrow \text{Domain} \longleftarrow \text{Ports}$$

1. **`domain`:** Pure Kotlin entity (`Team`) and value objects (`TeamId`, `TeamName`, `TeamDescription`). Zero imports from Android, Desktop, Compose, Coroutines, or SQLDelight.
2. **`ports`:** Technology-agnostic repository and system boundaries (`TeamRepository`, `IdGenerator`, `TimeProvider`, `TeamPersistenceException`).
3. **`application`:** Coordinates business rules through ports (`CreateTeamUseCase`, `GetCurrentTeamUseCase`). Returns explicit sealed outcome types (`CreateTeamResult`, `CurrentTeamResult`). Persistence failure is caught and surfaced explicitly, never swallowed.
4. **`adapters.persistence`:** Bridges `TeamRepository` to `TeamHubDatabase` (SQLDelight). Catches underlying SQL driver exceptions and wraps them into `TeamPersistenceException`.
5. **`presentation`:** Compose Multiplatform screens (`WelcomeScreen`, `CreateTeamScreen`, `TeamWorkspaceScreen`) driven by `TeamHubViewModel`. Composables observe `TeamHubState` via `StateFlow` and trigger actions via callbacks; composables never invoke repository or database logic directly.

---

## 3. Persistence Adapter Design & Platform Drivers

### Schema & Queries (`TeamHubDatabase.sq`)

* **Table `team_record`:** `id TEXT PRIMARY KEY`, `name TEXT NOT NULL`, `description TEXT`, `created_at_epoch_millis INTEGER NOT NULL`.
* **`insertTeam`:** Uses `INSERT OR REPLACE INTO team_record`.
* **`selectCurrentTeam`:** Retrieves the active team ordered by creation timestamp.

### Windows Desktop Driver

* Uses `JdbcSqliteDriver` persisting to `%LOCALAPPDATA%\TeamHub\teamhub.db`.
* Uses `PRAGMA user_version` to check existing schema state. If version is `0`, it invokes `TeamHubDatabase.Schema.create(driver)` and sets `PRAGMA user_version`. On subsequent launches, it safely bypasses creation, preventing "table already exists" crashes across restarts.

### Android Driver

* Uses `AndroidSqliteDriver` targeting application-private database `teamhub.db`.
* Handled automatically by Android SQLite helper lifecycle.

### Independence (No Cross-Device Sync)

* **Windows database:** Local file `A`.
* **Android database:** Local file `B`.
* Per Sprint Brief §4, **no synchronization** is performed between the two targets in TH-01.

---

## 4. Approved Deviations & Technical Observations

* **Single Gradle Module:** Rather than creating `:core:domain`, `:core:database`, and `:core:ui` subprojects, we used clean package encapsulation inside `:composeApp`. This minimized Gradle configuration overhead while preserving clean hexagonal boundaries.
* **Third-Party Driver Observation:** SQLDelight's `JdbcSqliteDriver` manages JDBC connections dynamically; tests verifying adapter error translation must target schema-less SQLite databases (`no such table`) rather than asserting driver closure semantics.