# ADR-005: Secondary Systems Language — Rust

- Status: Accepted
- Date: 2026-12-16
- Decision owner: Team Hub

## Context

Team Hub is primarily a Kotlin application ecosystem.

However, certain future components may benefit from systems-level performance, memory safety, predictable resource usage, or specialized low-level capabilities.

Introducing another language must have a clear engineering justification.

## Decision

Rust is approved as a secondary systems language.

Rust will not become a co-equal general-purpose application language.

Kotlin remains responsible for the primary application and product logic.

Rust may be used for specialized components where measurable benefits justify the additional complexity.

## Potential Responsibilities

- Synchronization engine.
- Offline operation engine and local change queues.
- File processing, hashing, and compression.
- Specialized local search and indexing.
- Future plugin runtime or sandboxing.
- Selected cryptographic integrations.
- Resource-intensive system operations.

These are potential responsibilities, not committed implementation requirements.

## Language Responsibilities

Kotlin owns:

- Product-level rules.
- Domain logic and use cases.
- Application orchestration.
- Backend and client application logic.

Rust may own specialized systems machinery behind stable interfaces.

## Integration Options

Potential integration mechanisms include:

- JNI or native libraries.
- C ABI or UniFFI.
- IPC through an independent local process.

The integration mechanism remains undecided.

## Consequences

Positive:

- Enables specialized systems components.
- Provides memory-safe systems programming capabilities.
- Allows performance-sensitive functionality to be isolated.

Trade-offs:

- Introduces cross-language integration complexity.
- Requires explicit interface and compatibility management.
- Increases testing and build-system responsibilities.
- Requires careful platform-specific integration.

## Architectural Constraints

- Rust components must not own unrelated product-level business logic.
- Cross-language contracts must be explicit and versionable.
- Rust implementation types must not leak into Kotlin domain models.
- Rust must be introduced only when its benefits justify its operational cost.

## Related Decisions

- ADR-001: Primary Application Language — Kotlin.
- ADR-007: Technology Independence Through Replaceable Boundaries.
