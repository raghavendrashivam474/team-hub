# Team Hub

**Beyond projects. A persistent home for teams.**

Team Hub is a modular, extensible operating environment for builder teams — connecting projects, collaboration, knowledge, governance, resources, and team continuity.

Its purpose is to help teams organize their people, coordinate their work, preserve collective knowledge, manage shared resources, and evolve without losing their history.

## Vision

Projects may end, members may change, and tools may evolve. A team's identity, knowledge, and collective history should endure.

Team Hub aims to provide a unified environment for that continuity.

## Core Domains

- **Organization** — Team identity, membership, and roles.
- **Projects** — Project lifecycle and execution.
- **Collaboration** — Tasks, discussions, and coordination.
- **Knowledge** — Shared documentation and decision records.
- **Governance** — Ownership, responsibilities, and agreements.
- **Finance** — Budgets, expenses, and financial transparency.
- **Resources** — Shared assets and references.
- **Continuity** — Team history, events, and institutional memory.

## Engineering Direction

The current architectural direction is:

- Kotlin-first ecosystem.
- Compose Multiplatform for the application UI.
- Ktor for backend services.
- PostgreSQL for shared persistence.
- SQLite for local persistence.
- Rust for specialized systems components where justified.
- Modular monolith with Hexagonal Architecture.
- Replaceable technology boundaries.
- Event-driven internal communication.

Technology choices are architectural baselines, subject to validation against actual requirements.

## Project Status

**Current Version:** v-TH-0.2.5 (Multi-Team Workspace Foundation)  
**Milestones Completed:**
- **TH-01:** First Manifestation — Team creation lifecycle, domain validation, and local persistence.
- **TH-02:** Session Continuity & Draft Lifecycle — Session restoration, hybrid autosave coordinator, diff inspection, and non-destructive recovery.
- **TH-02.5:** Multi-Team Workspace Foundation — Deterministic multi-team coexistence, active workspace switcher, team directory navigation, and in-place identity editing.

**Upcoming:**
- **TH-03:** Projects Domain, operational task boards, and team-scoped data isolation.

## Engineering Philosophy

> Technology should serve the architecture, not define its limits.

Build for today's requirements. Preserve the ability to evolve tomorrow.

## License

This project is licensed under the MIT License. See [LICENSE](LICENSE) for details.