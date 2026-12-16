# ADR-003: Local Persistence — SQLite and SQLDelight

- Status: Accepted
- Date: 2026-12-16
- Decision owner: Team Hub

## Context

Team Hub is intended to support local operation and future offline-capable workflows.

A local persistence mechanism is required independently of the shared server database.

## Decision

SQLite is selected as the local persistence technology.

SQLDelight is selected as the local SQL access layer.

## Responsibilities

SQLite will provide local structured persistence.

SQLDelight will provide typed SQL access and database integration for suitable Kotlin targets.

Potential local data includes:

- Cached team information.
- Local application state.
- Offline records.
- Pending operations.
- Locally available project data.

The exact data ownership and synchronization rules remain subject to further specification.

## Alternatives Considered

- SQLite with SQLDelight: Selected.
- PostgreSQL: Retained for shared server persistence.
- Other local persistence mechanisms: Not selected for the current baseline.

## Consequences

Positive:

- Establishes a lightweight local database.
- Supports local-first architectural possibilities.
- Keeps local persistence separate from shared server persistence.

Trade-offs:

- Local and server schemas require deliberate coordination.
- Offline synchronization introduces consistency challenges.
- Platform-specific storage behaviour requires validation.

## Architectural Constraints

- Local persistence must remain behind defined interfaces.
- Domain logic must not depend on SQLDelight implementation details.
- Synchronization must not be assumed merely because local persistence exists.
- Conflict resolution requires explicit policies.

## Related Decisions

- ADR-002: Primary Server Database — PostgreSQL.
- ADR-007: Technology Independence Through Replaceable Boundaries.
