# ADR-0002: Adopt Package-by-Feature Organization

## Status

Accepted

## Date

2026-12-28

## Context

The Laundry Room App backend requires a package organization strategy that supports maintainability, modularity, and incremental feature development.

The MVP contains three primary domain entities: LaundryRoom, Machine, and LaundrySession. Future functionality may introduce user management, notifications, analytics, and automatic machine detection.

The selected package organization must accommodate both conventional layered architecture and hexagonal architecture within the modular monolith established in ADR-0001.

Additionally, feature boundaries must account for the relationships and shared business invariants between domain entities rather than treating each entity as an independent feature.

## Decision Drivers

- Promote high cohesion and low coupling.
- Improve locality of change.
- Establish meaningful business-oriented module boundaries.
- Support different internal architectural styles.
- Minimize unnecessary cross-feature dependencies.
- Preserve shared transaction and concurrency guarantees.
- Support future feature expansion.
- Enable incremental architectural refactoring.

## Alternatives Considered

### Option A — Package by Layer

Organize classes into top-level packages according to technical responsibilities, such as controllers, services, repositories, domain entities, and DTOs.

**Advantages**

- Familiar organization for conventional Spring Boot applications.
- Technical responsibilities are immediately recognizable.
- Simple initial structure for small applications.
- Minimal package hierarchy.

**Disadvantages**

- Classes supporting the same business feature are distributed across multiple packages.
- Locality of change may decrease as the application grows.
- Feature boundaries are less explicit.
- Different internal architectural styles may be more difficult to accommodate.
- Future package restructuring may be necessary.

### Option B — Package by Feature

Organize classes into top-level packages according to cohesive business functionality.

Each feature may contain internal packages reflecting its architectural responsibilities when justified by its complexity.

**Advantages**

- Related functionality is grouped together.
- Feature boundaries are more explicit.
- Improves locality of change.
- Supports feature-specific architectural styles.
- Allows individual features to evolve independently.
- Provides a natural structure for future application capabilities.

**Disadvantages**

- Requires careful identification of feature boundaries.
- Cross-feature interactions require explicit dependency management.
- Technical responsibilities may be less immediately visible at the application level.
- Inconsistent internal package conventions may increase cognitive overhead.

### Option C — Initially Package by Layer and Refactor After the MVP

Begin development using conventional technical layers and subsequently reorganize the application around business features.

**Advantages**

- Provides experience with both package organization strategies.
- Allows feature boundaries to emerge during implementation.
- Provides practical experience with structural refactoring.

**Disadvantages**

- Introduces a planned restructuring effort after the MVP.
- Requires additional regression verification.
- May encourage dependencies that are difficult to separate later.
- Delays the benefits of explicit feature organization despite the current domain boundaries already being understood.

## Decision

The application will adopt Option B: package-by-feature organization with internal architectural layers where appropriate.

The MVP will contain the following primary packages:

| Package     | Responsibility                                                           |
|-------------|--------------------------------------------------------------------------|
| laundryroom | Laundry facility information and retrieval                               |
| laundry     | Machine configuration, availability, session management, and maintenance |
| common      | Genuinely shared functionality                                           |
| config      | Application-wide configuration                                           |

The laundry room feature will use a relatively flat internal package structure consistent with conventional layered architecture.

The laundry operations feature will use internal domain, application, adapter, and configuration packages consistent with Ports and Adapters principles.

### Machine and Session Feature Boundary

Machine and LaundrySession will remain distinct domain entities but will belong to the same laundry operations