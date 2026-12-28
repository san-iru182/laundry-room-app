# ADR-0001: Adopt a Hybrid Modular Monolith

## Status

Accepted

## Date

2026-12-28

## Context

The Laundry Room App MVP requires a backend that supports laundry facility retrieval, machine availability reporting, session lifecycle management, community corrections, and maintenance reporting.

While some features primarily involve straightforward data retrieval, others contain more complex business rules, state transitions, concurrency requirements, and cross-entity invariants.

The architecture must support incremental development, maintainability, testability, and future functionality without introducing unnecessary complexity during the MVP.

An additional project objective is to gain practical experience with both conventional layered architecture and hexagonal architecture, including their implementation costs, benefits, and trade-offs.

## Decision Drivers

- Deliver a functional MVP without excessive architectural complexity.
- Maintain clear separation of concerns and component responsibilities.
- Support a moderately rich domain model.
- Preserve business invariants and transaction consistency.
- Enable isolated testing of core business logic.
- Support future integrations and additional features.
- Gain practical experience with different architectural styles.
- Allow incremental architectural refactoring.

## Alternatives Considered

### Option A — Traditional Layered Monolith

Organize the backend using conventional controllers, services, repositories, and JPA entities.

**Advantages**

- Familiar Spring Boot development conventions.
- Lower initial implementation complexity.
- Fewer interfaces, adapters, and mapping components.
- Straightforward implementation of simple features.

**Disadvantages**

- Greater potential for coupling between business logic and infrastructure.
- Weaker framework-independent application boundaries.
- Less practical experience with Ports and Adapters.
- Additional refactoring may be necessary as domain complexity increases.

### Option B — Fully Hexagonal Monolith

Organize all features using explicit application ports, infrastructure adapters, and framework-independent application and domain components.

**Advantages**

- Strong dependency boundaries.
- Greater framework independence.
- Explicit application contracts.
- Improved isolation of infrastructure concerns.
- Consistent architectural conventions across features.

**Disadvantages**

- Greater initial implementation complexity.
- Additional interfaces, adapters, and mapping logic.
- Potentially unnecessary abstractions for straightforward features.
- Increased development and maintenance effort.

### Option C — Hybrid Modular Monolith

Organize the application into cohesive feature modules within a single deployable backend. Select architectural approaches according to each feature's responsibilities and complexity.

**Advantages**

- Balances implementation simplicity with architectural separation.
- Allows straightforward features to remain conventionally layered.
- Provides stronger boundaries for complex business functionality.
- Supports practical comparison of layered and hexagonal architecture.
- Allows individual features to evolve incrementally.

**Disadvantages**

- Introduces different internal architectural conventions between features.
- Requires contributors to understand both architectural approaches.
- Requires explicit documentation and enforcement of feature-specific boundaries.
- May require future refactoring to establish greater architectural consistency.

### Option D — Microservices

Organize application capabilities into independently deployable services.

**Advantages**

- Independent service deployment and scaling.
- Potential for stronger service-level isolation.

**Disadvantages**

- Introduces network communication and distributed failure scenarios.
- Complicates transaction management and cross-service consistency.
- Increases deployment, monitoring, and operational complexity.
- Provides limited practical benefit for the current MVP scope.

## Decision

The application will adopt Option C: a hybrid modular monolith.

The backend will consist of a single Spring Boot application backed by PostgreSQL, with logically separated feature modules.

The laundry room feature will use conventional layered architecture because its initial responsibilities primarily involve straightforward facility information retrieval.

The laundry operations feature will use hexagonal architecture with selected framework dependencies because it contains more substantial business behavior, session lifecycle management, concurrency requirements, and domain invariants.

The laundry operations feature will establish explicit application ports, infrastructure adapters, and framework-independent domain entities.

Spring transaction management and direct SLF4J usage will remain permitted within application services during the MVP to avoid unnecessary implementation complexity.

This approach is selected to balance product delivery, maintainability, architectural separation, and the project's educational objectives.

Microservices and distributed coordination infrastructure will not be introduced during the MVP.

## Consequences

### Positive

- The application can be developed and deployed as a single backend.
- Architectural complexity can be selected according to feature requirements.
- Core laundry operations can remain isolated from HTTP and persistence implementation details.
- Business logic can be tested independently of external infrastructure.
- Related machine and session operations can participate in local database transactions.
- Contributors can gain practical experience with both layered and hexagonal architecture.
- Individual features can be refactored without requiring a complete application redesign.

### Negative

- Contributors must understand multiple architectural styles.
- Different feature modules will follow different internal conventions.
- The laundry operations feature will require additional interfaces, adapters, and mapping components.
- Architectural consistency must be maintained through documentation, code review, and automated verification.
- Selected Spring and logging dependencies will remain within the application layer during the MVP.

## Reconsideration Criteria

This decision may be reconsidered when:

- Architectural differences