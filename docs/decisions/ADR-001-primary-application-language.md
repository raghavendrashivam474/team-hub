# ADR-001: Primary Application Language — Kotlin

- Status: Accepted
- Date: 2026-12-16
- Decision owner: Team Hub

## Context

Team Hub requires a primary application language capable of supporting its client applications, backend services, shared application logic, and long-term maintainability.

The architecture must support modularity, cross-platform development, and replaceable implementation boundaries.

## Decision

Kotlin is selected as the primary application language for Team Hub.

Kotlin will own:

- Main product logic.
- Domain logic and use cases.
- Backend services.
- Client application logic.
- Product-level orchestration.
- Application capabilities.

## Alternatives Considered

- TypeScript: Considered as an alternative primary ecosystem.
- Python: Considered for backend-oriented development.
- Rust: Considered for systems-oriented development.
- Kotlin: Selected as the primary application ecosystem.

## Consequences

Positive:

- Establishes one primary application language.
- Provides a Kotlin-native application ecosystem.
- Supports shared application logic across suitable platforms.
- Keeps specialized systems work separate from general product development.

Trade-offs:

- Platform suitability must be validated.
- Cross-platform UI capabilities require practical verification.
- Kotlin and Rust interoperability introduces an additional engineering boundary.

## Architectural Constraints

- Domain logic must remain framework-independent.
- Platform-specific functionality must be isolated.
- Public contracts must not expose implementation-specific types.
- Technology changes must remain isolated behind stable boundaries.

## Related Decisions

- ADR-004: Backend Framework — Ktor.
- ADR-005: Secondary Systems Language — Rust.
- ADR-007: Technology Independence Through Replaceable Boundaries.
