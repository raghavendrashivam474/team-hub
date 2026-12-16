# ADR-002: Primary Server Database — PostgreSQL

- Status: Accepted
- Date: 2026-12-16
- Decision owner: Team Hub

## Context

Team Hub requires a shared relational database capable of supporting organizational data, projects, collaboration, governance, financial records, and institutional memory.

The database implementation must remain isolated from domain logic.

## Decision

PostgreSQL is selected as the primary shared server database.

It will initially support:

- Team and membership records.
- Projects and operational data.
- Shared documentation metadata.
- Governance records.
- Financial records.
- Historical and continuity data.

## Alternatives Considered

- PostgreSQL: Selected as the primary shared database.
- SQLite: Selected separately for local persistence.
- Other relational databases: Not selected for the current baseline.

## Consequences

Positive:

- Establishes a common relational persistence foundation.
- Supports structured relationships across product domains.
- Provides a foundation for transactional shared data.

Trade-offs:

- Database operations require deliberate schema and migration management.
- Server persistence introduces operational requirements.
- Database-specific features must not leak into domain contracts.

## Architectural Constraints

- Database access must be isolated behind repository interfaces.
- Domain models must not depend on database-specific types.
- Database entities must not be exposed directly through public APIs.
- Schema evolution must be managed through migrations.

## Related Decisions

- ADR-003: Local Persistence — SQLite and SQLDelight.
- ADR-007: Technology Independence Through Replaceable Boundaries.
