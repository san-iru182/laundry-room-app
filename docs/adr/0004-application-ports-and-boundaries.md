# ADR-0004: Establish Application Ports and Dependency Boundaries

## Status

Accepted

## Date

2026-12-28

## Context

The Laundry Room App adopts a hybrid modular monolith containing conventional layered and hexagonal feature modules.

The laundry operations feature contains substantial business behavior, session lifecycle management, and concurrency requirements. Its application and domain logic must remain isolated from HTTP handling and persistence implementation details.

A strategy is required for defining application contracts, managing component dependencies, assembling dependencies, and transferring information across architectural boundaries.

The selected approach must balance architectural isolation, implementation complexity, maintainability, and the project's objective of gaining practical experience with Ports and Adapters.

## Decision Drivers

- Establish explicit application boundaries.
- Apply the Dependency Inversion Principle.
- Prevent infrastructure concerns from influencing domain behavior.
- Support isolated application and domain testing.
- Allow external adapters to evolve independently.
- Preserve stable application contracts during future refactoring.
- Avoid unnecessary interfaces and speculative abstractions.
- Support deterministic testing of time-dependent behavior.
- Gain practical experience with hexagonal architecture.

## Alternatives Considered

### Option A — Conventional Framework Dependencies

Application services depend directly on Spring Data repository interfaces, and controllers depend directly on concrete application services.

**Advantages**

- Familiar Spring Boot development conventions.
- Lower implementation complexity.
- Fewer interfaces and adapter classes.
- Straightforward dependency configuration.

**Disadvantages**

- Application services depend directly on persistence framework contracts.
- Application boundaries are less explicit.
- Infrastructure changes may require modifications to application services.
- Provides less practical experience with dependency inversion and Ports and Adapters.

### Option B — Explicit Outbound Ports Only

Application services define repository contracts implemented by infrastructure adapters, while controllers continue to depend directly on concrete application services.

**Advantages**

- Isolates application services from persistence implementation details.
- Supports dependency inversion at the persistence boundary.
- Introduces fewer interfaces than a formal Ports and Adapters implementation.
- Supports isolated application testing.

**Disadvantages**

- Application entry points are less explicitly defined.
- Inbound adapters depend on concrete service implementations.
- Introducing alternative implementations or transactional decorators may require additional refactoring.
- Provides less experience with explicit inbound application contracts.

### Option C — Explicit Inbound and Outbound Ports

Define application-owned interfaces for both application use cases and required infrastructure capabilities.

Inbound adapters invoke application use cases through inbound ports. Infrastructure adapters implement outbound ports.

**Advantages**

- Establishes explicit application contracts in both directions.
- Provides stronger architectural dependency boundaries.
- Isolates application services from concrete persistence implementations.
- Supports alternative inbound and outbound adapters.
- Facilitates isolated testing and future architectural refactoring.
- Provides practical experience with Ports and Adapters.

**Disadvantages**

- Requires additional interfaces and implementation classes.
- Introduces additional dependency configuration.
- Some interfaces may initially have only one implementation.
- Requires careful maintenance of application contracts.

## Decision

The application will adopt Option C for the laundry operations feature.

The laundry room feature will retain conventional layered dependencies because its initial responsibilities do not justify the same level of abstraction.

### Inbound Ports

Inbound ports will define the operations exposed by the laundry operations application layer.

| Inbound Port | Implementation |
|---|---|
| MachineQueryUseCase | MachineQueryService |
| LaundrySessionUseCase | LaundrySessionService |
| MachineMaintenanceUseCase | MachineMaintenanceService |

Web adapters will depend on these interfaces rather than concrete application services.

Application services will implement the corresponding inbound contracts and coordinate domain behavior, persistence operations, and transactions.

### Outbound Ports

Outbound ports will define the infrastructure capabilities required by application services.

| Outbound Port | Responsibility |
|---|---|
| MachineRepository | Machine retrieval, persistence, and exclusive modification coordination |
| LaundrySessionRepository | Active session retrieval and session persistence |
| MachineStatusQuery | Efficient and consistent retrieval of machine and active session information |

Persistence adapters will implement these contracts using Spring Data JPA and PostgreSQL.

Outbound ports must not expose JPA persistence entities, Spring Data repository types, or database-specific APIs.

Repository contracts will be designed around actual application requirements rather than generic CRUD capabilities.

A generic base repository and separate repository reader and writer interfaces will not be introduced during the MVP.

### Dependency Direction

Source-code dependencies within the laundry operations feature must point toward the application and domain layers.

- Inbound adapters depend on application-defined inbound ports.
- Application services depend on domain entities and outbound ports.
- Outbound adapters implement application-defined outbound ports.
- Persistence adapters and mappers may depend on domain entities.
- Domain entities must not depend on application services or infrastructure adapters.
- Application services must not depend directly on concrete infrastructure implementations.

The domain model will remain independent of Spring, JPA, HTTP, and logging frameworks.

### Application Commands and Results

The laundry operations feature will maintain separate application contracts and HTTP DTOs.

Web adapters will translate incoming HTTP request DTOs into application commands or individual use case arguments.

Application services will return application results, which web adapters will translate into HTTP response DTOs.

This approach was selected over returning domain entities directly or sharing HTTP DTOs with application services.

Although separate representations introduce additional mapping, they allow application contracts and HTTP contracts to evolve independently.

Java records will be preferred for commands, results, and DTOs.

Simple operations may accept individual arguments rather than introducing unnecessary command classes.

Mapping will initially be performed manually. Mapping frameworks will be introduced only when justified by actual complexity.

### Dependency Injection

Constructor injection will be used throughout the application.

The laundry room feature will use conventional Spring component discovery.

The laundry operations application services will be registered explicitly through Spring configuration classes.

Web controllers and persistence adapters will use conventional Spring component discovery.

This hybrid dependency assembly strategy provides practical experience with both automatic component registration and explicit dependency wiring.

Domain entities will be constructed directly and will not require a Spring application context.

### Time Management

Time-dependent application services will receive an injectable `java.time.Clock`.

The production clock will use UTC.

Application services will obtain the current time and supply it to domain operations.

Domain entities will not independently retrieve the current system time.

Tests may supply fixed or controlled clocks to verify time-dependent behavior deterministically.

A custom time provider interface will not be introduced because Java's Clock abstraction already provides the required capabilities.

### Accepted Framework Dependencies

The laundry operations application services will retain selected external dependencies during the MVP:

- Spring transaction management through `@Transactional`.
- SLF4J for application-level logging.

These dependencies represent intentional compromises between framework independence and implementation simplicity.

Transactional decorators implementing inbound ports may be evaluated after the MVP to move transaction management outside the application core.

A custom logging port will not be introduced solely to wrap the existing SLF4J abstraction.

### Interface Design Conventions

Interfaces will be introduced when they establish meaningful architectural contracts, isolate infrastructure concerns, or satisfy an explicit application requirement.

Interfaces will not automatically be created for every class.

Domain entities, entity mappers, and domain behavior components may remain concrete classes.

Additional ports and adapters will be introduced incrementally rather than created for hypothetical future integrations.

## Consequences

### Positive

- Application use cases expose explicit, infrastructure-independent contracts.
- Core business logic remains isolated from HTTP and persistence implementation details.
- Application services can be tested using repository test doubles and controlled clocks.
- HTTP contracts can evolve independently of application contracts.
- Infrastructure adapters can be modified without directly changing application services.
- Additional inbound and outbound adapters can be introduced when required.
- Explicit inbound ports provide suitable boundaries for future transactional decorators.
- Contributors gain practical experience with dependency inversion, interface design, and Ports and Adapters.

### Negative

- The laundry operations feature requires additional interfaces, adapters, commands, results, and mapping components.
- Some application interfaces will initially have only one implementation.
- Explicit bean registration introduces additional configuration code.
- Separate application and HTTP representations increase mapping and maintenance requirements.
- Contributors must understand architectural dependency directions and feature-specific conventions.
- Spring transaction management and SLF4J remain dependencies within application services during the MVP.
- Architecture verification is necessary to prevent dependency boundaries from deteriorating over time.

The additional complexity is an intentional trade-off supporting architectural isolation and the project's educational objectives.

## Reconsideration Criteria

This decision may be reconsidered when:

- Application contracts introduce unnecessary indirection without meaningful benefits.
- Mapping overhead becomes disproportionate to the benefits of separate representations.
- New external integrations require additional inbound or outbound ports.
- Repository contracts become too broad or expose unrelated capabilities.
- Cross-feature interactions require new application boundaries.
- Framework dependencies begin limiting application testability or flexibility.
- A post-MVP refactoring evaluates stronger application-layer independence.

The planned hexagonal architecture refactoring project may evaluate:

- Introducing transactional decorators around inbound use cases.
- Removing Spring transaction dependencies from application service implementations.
- Converting the laundry room feature toward explicit application ports and adapters.
- Reviewing whether existing interfaces and mappings continue to provide sufficient value.

Future architectural changes must preserve public API behavior, application functionality, domain invariants, and transaction guarantees.

## Related Documentation

- [Domain Model](../domain-model.md)
- [Backend Architecture](../architecture.md)
- [ADR-0001: Adopt a Hybrid Modular Monolith](0001-hybrid-modular-monolith.md)
- [ADR-0002: Adopt Package-by-Feature Organization](0002-package-by-feature.md)
- [ADR-0003: Adopt a Hybrid Domain and Persistence Entity Strategy](0003-domain-persistence-entity-strategy.md)