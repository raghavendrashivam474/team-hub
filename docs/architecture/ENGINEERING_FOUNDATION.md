# Team Hub — Engineering Foundation

**Version:** 1.0
**Date:** December 2026
**Status:** Approved Architectural Baseline

---

## 1. Engineering Philosophy

Technology should serve the architecture, not define its limits.

Team Hub must be designed to evolve without requiring an entire product rewrite whenever an individual technology becomes unsuitable.

The engineering approach prioritizes:

- Modularity.
- Replaceable technology boundaries.
- Explicit contracts.
- Maintainability.
- Operational simplicity.
- Testability.
- Evidence-based technology decisions.

Build for today's requirements. Preserve the ability to evolve tomorrow.

## 2. Architectural Style

### 2.1 Modular Monolith

The initial architecture will follow a modular monolith.

The application will be organized into independently understandable modules with explicit responsibilities and boundaries.

Modules should communicate through defined interfaces and internal domain events rather than accessing one another's implementation details.

Microservices are not an initial requirement.

### 2.2 Hexagonal Architecture

Team Hub will follow Hexagonal Architecture, also known as Ports and Adapters.

Conceptual layers:

- Domain: Business concepts, entities, and rules.
- Application: Use cases and application orchestration.
- Ports: Interfaces defining required capabilities.
- Adapters: Implementations connecting infrastructure and external systems.

Domain logic must remain independent of frameworks, databases, and delivery mechanisms.

## 3. Approved Technology Baseline

| Layer | Technology |
|---|---|
| Primary language | Kotlin |
| Supporting language | SQL |
| Secondary systems language | Rust |
| UI | Compose Multiplatform |
| Backend | Ktor |
| Server database | PostgreSQL |
| Local database | SQLite |
| Local SQL access | SQLDelight |
| Server database access | Exposed |
| Serialization | kotlinx.serialization |
| Concurrency | Kotlin Coroutines |
| API | REST + OpenAPI |
| Realtime communication | WebSockets |
| Authentication direction | OIDC-compatible |
| Authorization | RBAC |
| Internal event handling | Domain events |
| File storage | Storage abstraction; filesystem initially |
| Search | PostgreSQL full-text search initially |
| Deployment | Docker |
| Reverse proxy | Caddy |
| CI/CD | GitHub Actions |
| Observability | OpenTelemetry |

This is the approved baseline, not a claim that these technologies have already been integrated or validated together.

Dependency versions and platform compatibility must be verified during implementation.

## 4. Technology Independence

### 4.1 Core Principle

Every major technology must be replaceable without requiring a rewrite of the entire product.

Changes should remain isolated to the affected implementation layer while stable interfaces, contracts, and domain rules preserve the rest of the system.

### 4.2 Engineering Requirements

1. Domain logic must not depend on frameworks.
2. Infrastructure communicates through interfaces.
3. Database access is isolated behind repositories.
4. APIs use explicit, versioned contracts.
5. UI components must not directly access database implementations.
6. External integrations use adapters.
7. Configuration is externalized.
8. Domain events remain independent of message transport.
9. Platform-specific functionality is isolated.
10. Technology changes must be supported by regression tests.
11. ORM-specific objects must not leak into domain models.
12. Database-specific types must not leak into public APIs.
13. Explicit DTOs should be used instead of exposing database entities.
14. Business rules must not reside in controllers or UI components.
15. API and event contract compatibility should be maintained where practical.
16. Abstractions must provide genuine isolation or replacement value.

## 5. Kotlin and Rust Responsibilities

### 5.1 Kotlin — Primary Application Language

Kotlin owns:

- Main product logic.
- Domain logic and use cases.
- Backend services.
- Client application logic.
- Product-level orchestration.
- Application capabilities.

### 5.2 Rust — Specialized Systems Components

Rust is approved as a secondary systems language.

It may be used where measurable benefits justify the additional complexity.

Potential responsibilities include:

- Synchronization engine.
- Offline operation engine.
- Local change queues.
- File processing.
- Hashing and compression.
- Specialized local search and indexing.
- Future plugin runtime or sandboxing.
- Selected cryptographic integrations.
- Resource-intensive system operations.

Rust is not intended to become a second general-purpose application layer.

### 5.3 Language Boundary

Kotlin should own product-level rules and coordination.

Rust components must communicate through stable, explicit interfaces.

Potential integration mechanisms:

- JNI or native libraries.
- C ABI or UniFFI.
- IPC through an independent local process.

The integration mechanism has not yet been selected.

Avoid exposing Rust implementation types directly to Kotlin domain code.

## 6. Persistence Strategy

### 6.1 PostgreSQL

PostgreSQL is the approved primary shared database.

It will initially support:

- Team and membership records.
- Projects and operational data.
- Shared documentation metadata.
- Governance records.
- Financial records.
- Historical and continuity data.

### 6.2 SQLite

SQLite is the approved local persistence technology.

It is intended to support local data and future offline-capable operation.

SQLDelight is the selected local SQL access layer.

### 6.3 Server Persistence

Exposed is the selected server-side persistence layer.

Database-specific implementation details must remain isolated from domain logic.

## 7. Communication and Events

### 7.1 REST and OpenAPI

REST is the initial API direction.

OpenAPI will describe explicit API contracts.

### 7.2 WebSockets

WebSockets are the approved direction for realtime communication where required.

### 7.3 Domain Events

Internal modules will communicate through domain events where appropriate.

Domain event definitions must not depend on a particular broker or transport.

An external event infrastructure is not an initial requirement.

## 8. Identity and Access

The current direction includes:

- OIDC-compatible authentication.
- Role-Based Access Control.
- Explicit team-level authorization boundaries.

Detailed identity, tenant isolation, membership lifecycle, and permission semantics require further specification.

## 9. Deployment Direction

The deployment philosophy is hybrid-ready.

Potential environments:

1. Local operation.
2. LAN or team-hosted operation.
3. Optional cloud or remote operation.

Docker is the selected deployment packaging direction.

Caddy is the selected reverse proxy direction.

The authoritative data model, offline synchronization protocol, conflict resolution, and deployment topology remain open engineering questions.

## 10. Extensibility

The architecture is intended to support a future plugin architecture.

However:

- Plugin interfaces must have stable contracts.
- Plugins must not bypass domain boundaries.
- Permissions and security boundaries must be explicit.
- A plugin marketplace is not an initial requirement.
- Extension mechanisms should be implemented only when actual requirements justify them.

## 11. Testing and Quality

The engineering process should progressively establish:

- Unit tests for domain and application logic.
- Integration tests for infrastructure adapters.
- Contract tests for API boundaries.
- Regression tests for technology replacements.
- End-to-end tests for critical workflows.

CI should enforce agreed quality checks before changes are merged.

## 12. Observability

OpenTelemetry is the selected observability direction.

The implementation should introduce appropriate logs, metrics, and traces as operational requirements emerge.

Observability must not become an excuse for unnecessary telemetry or collection of sensitive information.

## 13. Architecture Decision Records

Significant architectural decisions should be preserved independently.

Initial ADR subjects:

- ADR-001: Primary Application Language — Kotlin.
- ADR-002: Primary Server Database — PostgreSQL.
- ADR-003: Local Persistence — SQLite and SQLDelight.
- ADR-004: Backend Framework — Ktor.
- ADR-005: Secondary Systems Language — Rust.
- ADR-006: Modular Monolith and Hexagonal Architecture.
- ADR-007: Technology Independence Through Replaceable Boundaries.
- ADR-008: Multi-Team Workspace Foundation and Storage Architecture.

Each ADR should record context, decision, alternatives, consequences, and status.

## 14. Unresolved Engineering Questions

The following require investigation before implementation:

- Compose Multiplatform web target suitability.
- Exact Kotlin and Rust integration mechanism.
- Offline synchronization protocol.
- Conflict detection and resolution policies.
- Authoritative data model across deployment modes.
- Identity and tenant isolation model.
- Platform-specific storage behaviour.
- Exact dependency and toolchain versions.

These questions must be resolved through engineering evidence rather than assumptions.

## 15. Reconsideration Policy

Technology decisions may be revisited when:

- Actual requirements are not served by the current choice.
- Measurable performance limitations emerge.
- Platform incompatibility is demonstrated.
- Maintenance or ecosystem risks justify a change.
- Operational complexity becomes unreasonable.

Technology must not be changed solely for novelty or fashion.

---

**Document:** Team Hub Engineering Foundation
**Version:** 1.0
**Maintained in:** docs/architecture/
