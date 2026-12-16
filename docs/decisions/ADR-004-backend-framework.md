# ADR-004: Backend Framework — Ktor

- Status: Accepted
- Date: 2026-12-16
- Decision owner: Team Hub

## Context

Team Hub requires a backend framework compatible with its Kotlin-first application ecosystem.

The backend must support APIs, authentication integration, persistence adapters, realtime communication, and modular application services.

## Decision

Ktor is selected as the initial backend framework.

It will support:

- HTTP APIs.
- Application service delivery.
- Authentication integration.
- Serialization.
- WebSocket communication where required.
- Integration with server-side persistence.

## Alternatives Considered

- Ktor: Selected.
- Spring Boot: Considered as an alternative JVM backend framework.

Ktor was preferred for the initial lightweight, Kotlin-native backend direction.

## Consequences

Positive:

- Maintains alignment with the primary application language.
- Provides a Kotlin-native server framework.
- Supports modular backend implementation.

Trade-offs:

- Framework capabilities and ecosystem maturity must be evaluated during implementation.
- Application lifecycle and dependency management require deliberate design.
- Framework-specific types must remain outside domain logic.

## Architectural Constraints

- Business rules must not reside in route handlers.
- Application use cases must remain independently testable.
- HTTP transport must be treated as an adapter.
- API contracts must remain explicit and versioned.

## Related Decisions

- ADR-001: Primary Application Language — Kotlin.
- ADR-007: Technology Independence Through Replaceable Boundaries.
