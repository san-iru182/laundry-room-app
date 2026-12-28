# Architecture Decision Records

## Overview

Architecture Decision Records (ADRs) document significant architectural decisions made throughout the development of the Laundry Room App.

Each ADR captures the context, alternatives, reasoning, and consequences associated with a decision.

While the [Backend Architecture](../architecture.md) describes the intended system architecture, ADRs preserve the reasoning behind its design and evolution.

## Decision Index

| ID   | Decision                                                                                    | Status   |
|------|---------------------------------------------------------------------------------------------|----------|
| 0001 | [Hybrid modular monolith](0001-hybrid-modular-monolith.md)                                  | Accepted |
| 0002 | [Package-by-feature organization](0002-package-by-feature.md)                               | Accepted |
| 0003 | [Hybrid domain and persistence entity strategy](0003-domain-persistence-entity-strategy.md) | Accepted |
| 0004 | [Application ports and dependency boundaries](0004-application-ports-and-boundaries.md)     | Accepted |
| 0005 | [Transaction management and concurrency control](0005-transactions-and-concurrency.md)      | Accepted |
| 0006 | [Standardized API error handling](0006-api-error-handling.md)                               | Accepted |
| 0007 | [Automated testing and architecture verification](0007-testing-strategy.md)                 | Accepted |

## When to Create an ADR

An ADR should be created when a decision significantly affects:

- System architecture or deployment.
- Component responsibilities and dependency boundaries.
- Technology selection.
- Data integrity and concurrency guarantees.
- Public contracts and integration boundaries.
- Maintainability, scalability, or testability.

Routine implementation decisions do not necessarily require an ADR.

## ADR Conventions

- Use the provided [ADR template](template.md).
- Assign the next available four-digit identifier.
- Use descriptive, lowercase, hyphen-separated filenames.
- Document meaningful alternatives and trade-offs.
- Include relevant reconsideration criteria.
- Update the decision index when adding or changing an ADR.

Filename example:

`0001-hybrid-modular-monolith.md`

## Decision Statuses

| Status     | Description                                        |
|------------|----------------------------------------------------|
| Proposed   | Decision is under consideration.                   |
| Accepted   | Decision has been approved and guides development. |
| Deprecated | Decision is no longer applicable.                  |
| Superseded | Decision has been replaced by a subsequent ADR.    |

## Revisiting Decisions

Accepted ADRs should generally preserve their original decision context and reasoning.

When a significant architectural decision changes, a new ADR should document the replacement decision. The original ADR should be marked as superseded and reference the new ADR.

This preserves the architectural history of the application.