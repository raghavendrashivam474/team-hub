# ADR-006: Modular Monolith and Hexagonal Architecture

- Status: Accepted
- Date: 2026-12-16
- Decision owner: Team Hub

## Context

Team Hub contains multiple interconnected product domains.

These domains require clear boundaries without introducing premature distributed-system complexity.

The architecture must support modular development, independent testing, and future evolution.

## Decision

Team Hub will initially use a modular monolith structured around Hexagonal Architecture (Ports and Adapters).

The system will be organized into modules with explicit responsibilities and controlled interactions.

## Architectural Structure

### Modular Monolith

- Modules represent distinct product or infrastructure responsibilities.
- Module boundaries must be explicit.
- Internal communication should use defined interfaces and domain events.
- Modules must not access one another's private implementation details.
- Deployment initially remains unified.

### Hexagonal Architecture

The architecture distinguishes:

- Domain: Core business concepts and rules.
- Application: Use cases and orchestration.
- Ports: Interfaces defining required capabilities.
- Adapters: Implementations connecting infrastructure and external systems.

## Alternatives Considered

- Traditional layered monolith.
- Microservices.
- Modular monolith with Hexagonal Architecture.

The modular monolith was selected to balance clear boundaries with operational simplicity.

Microservices are not an initial requirement.

## Consequences

Positive:

- Clearer separation of responsibilities.
- Easier isolated testing.
- Reduced premature infrastructure complexity.
- Better preparation for future module evolution.

Trade-offs:

- Module boundaries require discipline.
- Shared contracts must be carefully managed.
- A modular monolith does not automatically guarantee modularity.

## Architectural Constraints

- Domain logic must remain independent of infrastructure.
- Cross-module access must follow defined contracts.
- Internal events must not depend on external transport.
- Modules must expose only intentional public interfaces.
- Distributed services should be considered only when justified by demonstrated requirements.

## Future Evolution

The architecture may evolve when operational evidence justifies it.

Such evolution must preserve domain boundaries and avoid unnecessary rewrites.

## Related Decisions

- ADR-001: Primary Application Language — Kotlin.
- ADR-007: Technology Independence Through Replaceable Boundaries.
