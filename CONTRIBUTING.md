# Contributing to Team Hub

Thank you for your interest in contributing to Team Hub.

Team Hub is being developed as a modular, extensible operating environment for builder teams. Contributions should support its long-term vision, engineering principles, and architectural direction.

## Current Project Status

Team Hub is actively progressing through its foundational engineering roadmap (currently at milestone **TH-02.5** / -TH-0.2.5). Core multi-team workspace management, session restoration, draft autosave/recovery, and local SQLite persistence are implemented.

Development workflows, module boundaries, and contribution requirements may evolve as the project matures.

## Before Contributing

1. Read the project README.
2. Understand the product vision and engineering direction.
3. Check existing issues and discussions before proposing substantial changes.
4. For significant architectural changes, discuss the proposal before implementation.

## Contribution Guidelines

- Keep changes focused and reasonably scoped.
- Prefer clear, maintainable implementations.
- Respect established module boundaries.
- Avoid unnecessary dependencies and abstractions.
- Do not introduce framework dependencies into domain logic.
- Document important architectural decisions.
- Include appropriate tests when implementation begins.
- Never commit credentials, secrets, or private information.

## Pull Requests

A pull request should:

- Explain the problem being addressed.
- Describe the proposed solution.
- Identify affected components or modules.
- Include relevant testing information.
- Document architectural implications where applicable.

Keep pull requests focused on one logical change.

## Issues

When reporting an issue, include:

- A clear description.
- Steps to reproduce, where applicable.
- Expected and actual behaviour.
- Relevant environment information.

## Engineering Philosophy

Technology should serve the architecture, not define its limits.

Contributions should preserve modularity, explicit boundaries, and the ability to evolve.
