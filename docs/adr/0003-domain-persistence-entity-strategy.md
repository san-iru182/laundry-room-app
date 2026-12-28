# ADR-0003: Adopt a Hybrid Domain and Persistence Entity Strategy

## Status

Accepted

## Date

2026-12-28

## Context

The Laundry Room App uses a moderately rich domain model to encapsulate business behavior, lifecycle operations, and invariants.

The backend uses Spring Data JPA and PostgreSQL for persistence. A decision is required regarding whether domain entities should also serve as JPA persistence entities or whether separate representations should be maintained.

The laundry room feature primarily involves straightforward facility information retrieval, while the laundry operations feature contains more complex business behavior, session lifecycle management, and consistency requirements.

The selected entity strategy must support the hybrid architecture established in ADR-0001 while balancing framework independence, implementation complexity, and maintainability.

An additional project objective is to gain practical experience with both combined and separate domain and persistence representations.

## Decision Drivers

- Preserve encapsulation of domain behavior and business invariants.
- Maintain framework independence within the core laundry operations domain.
- Minimize unnecessary mapping and implementation complexity.
- Support independent evolution of domain and persistence representations where appropriate.
- Enable isolated domain unit testing.
- Preserve database integrity and transaction guarantees.
- Gain practical experience with conventional JPA development and hexagonal architecture.

## Alternatives Considered

### Option A — Combined Domain and Persistence Entities

Use JPA-annotated domain entities throughout the application.

Each entity encapsulates business behavior while also defining its database persistence mapping.

**Advantages**

- Fewer classes and less boilerplate.
- No additional mapping between domain and persistence representations.
- Direct use of Hibernate dirty checking.
- Familiar Spring Boot and JPA development conventions.
- Straightforward implementation for domains that map naturally to relational tables.

**Disadvantages**

- Domain entities depend on JPA.
- Domain design must accommodate persistence framework requirements.
- Database mapping changes may affect domain classes.
- Persistence concerns may influence domain relationships and behavior.
- Provides weaker separation between business logic and infrastructure.

### Option B — Separate Domain and Persistence Entities

Maintain framework-independent domain entities and separate JPA persistence entities throughout the application.

Persistence adapters and mappers translate between the two representations.

**Advantages**

- Strong separation between business behavior and persistence concerns.
- Domain entities remain independent of JPA and Hibernate.
- Domain and persistence representations can evolve independently.
- Persistence-specific relationships and configuration remain within infrastructure.
- Supports formal Ports and Adapters architecture.

**Disadvantages**

- Requires additional entity classes and mapping components.
- Introduces mapping maintenance and testing requirements.
- Changes to domain objects must be explicitly persisted.
- Generated identifiers and existing managed entity updates require careful handling.
- May introduce unnecessary complexity for straightforward data retrieval features.

### Option C — Hybrid Entity Strategy

Select an entity representation strategy according to each feature's responsibilities and architectural requirements.

Use combined entities for straightforward layered features and separate entities for features requiring stronger domain isolation.

**Advantages**

- Balances implementation simplicity with framework independence.
- Avoids unnecessary mapping for straightforward features.
- Protects complex domain behavior from persistence concerns.
- Supports the application's hybrid architectural approach.
- Provides practical experience with both entity strategies.

**Disadvantages**

- Introduces different persistence conventions across feature modules.
- Contributors must understand both persistence approaches.
- Requires explicit documentation of feature-specific dependency rules.
- Retains some mapping complexity within the laundry operations feature.

## Decision

The application will adopt Option C: a hybrid domain and persistence entity strategy.

### Laundry Room Feature

The LaundryRoom class will serve as both a domain entity and a JPA persistence entity.

The laundry room service will interact directly with a Spring Data JPA repository.

Separate persistence entities and persistence mappers will not be introduced for this feature during the MVP.

This approach is sufficient because the feature primarily represents facility information and straightforward retrieval operations.

### Laundry Operations Feature

The Machine and LaundrySession domain entities will be implemented as framework-independent Java classes.

Separate JPA persistence entities will represent their database-mapped state.

The proposed persistence representations are:

- MachineEntity
- LaundrySessionEntity

Persistence adapters will implement application-defined repository ports and use mappers to translate between domain and persistence representations.

Domain entities will not contain JPA annotations or depend on Hibernate, Spring, or database-specific APIs.

Relationships between domain entities will be represented through identifiers where appropriate.

In particular, Machine will reference its laundry room through a room identifier rather than directly depending on the JPA-annotated LaundryRoom class.

### Persistence Conventions

- Domain entities will encapsulate business behavior and protect their invariants.
- Persistence entities will represent database-mapped state.
- Persistence mappers must preserve valid domain state during reconstitution.
- Changes to framework-independent domain entities must be explicitly persisted through repository ports.
- Persistence adapters must correctly handle generated identifiers and updates to existing records.
- Persistence adapters must preserve established transaction and locking guarantees.
- Database constraints will complement application-level invariant enforcement.
- Persistence entities must not be directly exposed through the HTTP API.

Separate persistence representations must not introduce duplicate implementations of business rules.

## Consequences

### Positive

- Core laundry operations remain independent of JPA and Hibernate.
- Domain entities can be tested without external infrastructure.
- Persistence mapping requirements do not directly dictate the laundry operations domain model.
- Straightforward laundry room functionality avoids unnecessary mapping overhead.
- Domain and persistence representations can evolve independently where necessary.
- Contributors gain practical experience with conventional JPA entities and framework-independent domain entities.
- Future architectural refactoring can build upon the established separation.

### Negative

- The laundry operations feature requires additional persistence entities and mappers.
- Changes to domain fields may require corresponding persistence and mapping updates.
- Mapping and entity reconstitution introduce additional opportunities for defects.
- Hibernate does not automatically track modifications to separate domain objects.
- Persistence adapters require careful handling of existing managed entities and generated identifiers.
- Additional integration tests are required to verify mapping correctness.
- Contributors must understand different entity management conventions across the two features.

The additional complexity within the laundry operations feature is an intentional trade-off supporting architectural isolation and the project's educational objectives.

## Reconsideration Criteria

This decision may be reconsidered when:

- The laundry room feature develops substantial business behavior.
- Persistence framework requirements begin limiting the laundry room domain design.
- Additional persistence mechanisms or external integrations are introduced.
- Mapping overhead becomes disproportionate to the benefits of separate representations.
- Differences between entity strategies create significant maintenance difficulties.
- A post-MVP architectural refactoring evaluates stronger framework independence across the application.

The laundry room feature may transition toward separate domain and persistence representations during the planned hexagonal architecture refactoring project.

Such a transition must preserve existing application behavior, API contracts, persisted data, business invariants, and transaction guarantees.

## Related Documentation

- [Domain Model](../domain-model.md)
- [Backend Architecture](../architecture.md)
- [ADR-0001: Adopt a Hybrid Modular Monolith](0001-hybrid-modular-monolith.md)
- [ADR-0002: Adopt Package-by-Feature Organization](0002-package-by-feature.md)