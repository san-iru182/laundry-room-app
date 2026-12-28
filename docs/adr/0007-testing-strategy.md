# ADR-0007: Establish Automated Testing and Architecture Verification

## Status

Accepted

## Date

2026-12-28

## Context

The Laundry Room App contains domain behavior, session lifecycle management, persistence mappings, HTTP contracts, transaction boundaries, and concurrency requirements that must remain correct throughout development.

The application adopts a hybrid architecture combining conventional layered architecture and hexagonal architecture. These architectural boundaries must be maintained as new functionality is introduced.

Additionally, the application relies on PostgreSQL-specific capabilities, including partial unique indexes and pessimistic row-level locking.

A comprehensive automated testing strategy is required to verify application behavior, database integrity, architectural compliance, and regression safety.

The project also anticipates a post-MVP architectural refactoring toward a more formal hexagonal architecture. Automated tests must provide a reliable safety net for evaluating and performing these changes.

## Decision Drivers

- Verify domain behavior and business invariants.
- Detect regressions during incremental development.
- Verify transaction atomicity and concurrency guarantees.
- Test against the actual database technology.
- Maintain deterministic and reproducible tests.
- Enforce architectural dependency boundaries.
- Support continuous integration.
- Balance test execution speed with verification completeness.
- Support future architectural refactoring.
- Gain practical experience with professional software testing tools and practices.

## Alternatives Considered

### Testing Scope

#### Option A — Primarily Unit Testing

Focus on isolated tests of individual classes and application services using mocked dependencies.

**Advantages**

- Fast test execution.
- Minimal infrastructure requirements.
- Straightforward isolation of individual components.
- Rapid feedback during development.

**Disadvantages**

- Cannot independently verify database constraints or transaction behavior.
- Mocked repositories may behave differently from actual persistence implementations.
- Provides limited verification of component integration.
- Cannot establish actual database concurrency guarantees.

#### Option B — Primarily Full Application Integration Testing

Test application behavior primarily through the complete Spring Boot application and database.

**Advantages**

- Exercises interactions between actual application components.
- Verifies persistence, configuration, and application behavior together.
- Provides confidence in integrated functionality.

**Disadvantages**

- Slower test execution.
- Greater infrastructure requirements.
- Failures may be more difficult to isolate.
- Inefficient for testing numerous individual domain behavior combinations.

#### Option C — Testing Pyramid

Combine a large foundation of focused unit tests with component tests, integration tests, and a smaller number of end-to-end tests.

**Advantages**

- Balances execution speed with verification completeness.
- Supports isolated testing of business behavior.
- Verifies infrastructure and component interactions where necessary.
- Provides effective regression protection.
- Allows failures to be diagnosed at appropriate architectural boundaries.

**Disadvantages**

- Requires multiple testing approaches and tools.
- Requires careful selection of appropriate test boundaries.
- May introduce redundant tests if responsibilities are poorly defined.

### Database Integration Testing

#### Option A — In-Memory H2 Database

Use an embedded relational database for persistence integration tests.

**Advantages**

- Fast startup.
- Minimal external infrastructure.
- Simple test environment configuration.

**Disadvantages**

- Does not fully reproduce PostgreSQL behavior.
- Database-specific constraints and locking semantics may differ.
- May introduce misleading confidence in persistence correctness.

#### Option B — Shared PostgreSQL Test Database

Use a PostgreSQL instance provided through Docker Compose or continuous integration service containers.

**Advantages**

- Tests execute against the actual database technology.
- Supports PostgreSQL-specific constraints and locking behavior.
- Can reuse existing database infrastructure.

**Disadvantages**

- Database lifecycle management requires additional configuration.
- Test data isolation and cleanup must be carefully managed.
- Tests depend on an externally configured database.
- Environment differences may reduce reproducibility.

#### Option C — Testcontainers

Use Testcontainers to provision disposable PostgreSQL instances during integration testing.

**Advantages**

- Tests execute against the actual database technology.
- Database lifecycle is managed programmatically.
- Supports reproducible and isolated test environments.
- Supports production-equivalent Flyway migrations.
- Enables realistic transaction and concurrency testing.

**Disadvantages**

- Requires a compatible Docker environment.
- Introduces container startup overhead.
- Requires additional test dependencies and configuration.
- Test data isolation remains necessary when containers are shared.

### Architectural Verification

#### Option A — Documentation and Manual Code Review

Rely on architectural documentation and developer review to enforce dependency boundaries.

**Advantages**

- No additional testing infrastructure.
- Allows contextual evaluation of architectural decisions.
- Supports review of design considerations that cannot be easily automated.

**Disadvantages**

- Architectural violations may be overlooked.
- Enforcement depends on reviewer consistency.
- Provides no automatic detection of dependency regressions.

#### Option B — Automated Architecture Testing with ArchUnit

Express architectural dependency rules as automated tests, supplemented by documentation and code review.

**Advantages**

- Automatically detects prohibited dependencies.
- Provides continuous architectural verification through CI.
- Makes architectural constraints explicit and executable.
- Supports regression protection during architectural refactoring.

**Disadvantages**

- Requires additional testing dependencies.
- Architecture rules must be maintained as the application evolves.
- Incorrectly defined rules may prohibit legitimate dependencies.
- Automated dependency verification does not replace architectural judgment or code review.

## Decision

The application will adopt a testing pyramid strategy supported by real PostgreSQL integration testing, automated architecture verification, and code coverage reporting.

### Testing Technologies

| Technology | Responsibility |
|---|---|
| JUnit Jupiter | Test execution and organization |
| AssertJ | Readable test assertions |
| Mockito | Test doubles and dependency verification |
| Spring Boot Test | Application integration testing |
| MockMvc | HTTP adapter testing |
| Testcontainers | Disposable PostgreSQL integration databases |
| ArchUnit | Architectural dependency verification |
| JaCoCo | Code coverage measurement |
| Maven Surefire | Unit and focused component test execution |
| Maven Failsafe | Integration test execution |

Compatible dependency versions and configuration will be established incrementally during implementation.

### Domain Unit Testing

Domain entities and domain behavior components will be tested independently of Spring and PostgreSQL.

Tests will verify:

- Machine configuration and duration resolution.
- Machine status derivation.
- Laundry session creation and reconstitution.
- Session closure and cancellation.
- Remaining-time corrections.
- Early cycle completion.
- Timestamp boundaries.
- Valid and invalid state transitions.
- Business invariant enforcement.

Parameterized tests should be used when they improve the clarity and coverage of related behavioral scenarios.

Time-dependent tests will use explicitly supplied timestamps rather than depend on the current system time.

### Application Service Testing

Application services will be tested using repository test doubles, real domain entities, and controlled clocks.

Tests will verify:

- Use case coordination.
- Resource existence validation.
- Operation preconditions.
- Domain operation invocation.
- Persistence requests.
- Stale session rejection.
- Expected exception behavior.

Mocks should primarily isolate architectural boundaries rather than replace the domain behavior being tested.

Mock-based tests cannot independently establish database locking, transaction isolation, or transaction rollback guarantees.

### Persistence Integration Testing

Persistence integration tests will use PostgreSQL 17 instances managed through Testcontainers.

Production-equivalent Flyway migrations will establish the integration test schema.

Tests will verify:

- JPA persistence mappings.
- Repository adapter behavior.
- Domain and persistence entity mapping.
- Entity reconstitution.
- Generated identifiers.
- Updates to existing persisted records.
- Foreign key and check constraints.
- Partial unique index enforcement.
- Specialized machine status retrieval queries.

Integration tests must not depend on a developer's normal application database.

Containers may be shared across related tests when appropriate, provided test data isolation and reproducibility are maintained.

H2 will not be used as a substitute for PostgreSQL-specific integration testing.

### Transaction and Concurrency Testing

Transaction and concurrency guarantees will be verified through integration tests using actual PostgreSQL transactions.

Required scenarios include:

- Concurrent session creation targeting the same machine.
- Concurrent session creation targeting different machines.
- Concurrent session creation and maintenance reporting.
- Concurrent session closure attempts.
- Rejection of mutations targeting outdated session identifiers.
- Atomic rollback of failed maintenance operations.
- Database rejection of duplicate active sessions.
- Consistent retrieval of machine and active session information.

Concurrency tests will use independent transactions, controlled synchronization, and bounded execution timeouts.

Tests must not rely exclusively on arbitrary sleep durations to coordinate concurrent execution.

Concurrency tests should verify established invariants and permitted outcomes rather than assume a particular thread execution order.

Test setup and cleanup must account for transaction visibility between independently executing operations.

### HTTP Adapter Testing

MockMvc will be used to verify HTTP adapter behavior.

Focused web tests may mock inbound application ports or application services to isolate HTTP responsibilities.

Tests will verify:

- Request routing.
- JSON deserialization.
- Request validation.
- Command and argument mapping.
- Response serialization.
- HTTP status conventions.
- Standardized Problem Details responses.
- Application-specific error codes.
- Request correlation behavior.

A smaller number of full application integration tests will verify interactions between actual controllers, application services, persistence adapters, and PostgreSQL.

### Architectural Verification

ArchUnit will be used to automatically verify established architectural dependency rules.

Initial architecture rules will verify that:

- Laundry operations domain classes do not depend on application services.
- Laundry operations domain classes do not depend on infrastructure adapters.
- Laundry operations domain classes do not depend on Spring, JPA, or logging frameworks.
- Application services do not depend directly on web or persistence adapters.
- Controllers do not directly access repositories.
- Application services do not depend on HTTP DTOs.
- Persistence entities remain within their intended infrastructure boundaries.
- Feature modules do not contain circular dependencies.

Architecture tests must respect the intentional differences between feature modules.

JPA dependencies within the laundry room feature and selected Spring transaction and SLF4J dependencies within laundry operations application services are permitted during the MVP.

Architecture rules will be introduced incrementally alongside the components they govern.

Automated architectural verification will supplement rather than replace code review and architectural documentation.

### Code Coverage

JaCoCo will generate automated code coverage reports.

Initial coverage goals are:

| Component | Target |
|---|---|
| Pure domain logic | At least 90% branch coverage |
| Application services | At least 80% branch coverage |
| Overall backend | At least 80% line coverage |
| Critical business invariants | Explicit behavioral test coverage |

These targets represent initial engineering goals rather than mandatory CI thresholds.

Coverage enforcement may be introduced after a meaningful implementation baseline has been established.

Code coverage will be used to identify potentially untested behavior rather than treated as independent evidence of software correctness.

Meaningful assertions, boundary conditions, failure scenarios, and business invariant verification will take priority over maximizing coverage percentages.

### Test Organization

Test packages will generally mirror production feature packages.

Reusable test fixtures, builders, and infrastructure configuration may reside in dedicated test support packages.

Tests will follow these naming conventions:

| Convention | Purpose |
|---|---|
| *Test.java | Unit, architecture, and focused component tests |
| *IT.java | Database and full application integration tests |

Maven Surefire will execute the fast test suite.

Maven Failsafe will execute integration tests during the Maven verification lifecycle.

### Continuous Integration

The complete automated verification lifecycle will execute through GitHub Actions using Maven:

```bash
./mvnw -B clean verify
```

The existing PostgreSQL CI service will remain available until database-dependent tests have been migrated to Testcontainers and the new configuration has been verified.

The redundant PostgreSQL service may then be removed from the workflow.

Test failures and architecture rule violations must cause the corresponding CI verification step to fail.

### Development Testing Practices

Test-driven development will be encouraged selectively, particularly for domain behavior and application use cases with established operation contracts.

Implementation should proceed through small vertical slices, with relevant tests introduced alongside functionality.

Testing infrastructure will be introduced incrementally rather than requiring every testing tool to be configured before feature development begins.

Tests should remain deterministic, readable, focused, and maintainable.

### Future Refactoring

Automated tests will provide a regression safety net for the planned post-MVP hexagonal architecture refactoring.

Refactoring must preserve:

- Public API behavior.
- Domain behavior and business invariants.
- Database integrity.
- Transaction atomicity.
- Concurrency guarantees.
- Existing application functionality.

Behavioral tests should avoid unnecessary dependence on internal implementation details so that architectural changes do not require unrelated test rewrites.

Architecture tests may be updated when an architectural change has been explicitly approved and documented.

## Consequences

### Positive

- Domain and application behavior can be verified through fast, focused tests.
- Persistence behavior is tested against the actual database technology.
- PostgreSQL-specific constraints and locking guarantees can be verified.
- HTTP contracts and standardized error responses receive dedicated verification.
- Architectural dependency violations can be detected automatically.
- Continuous integration provides consistent regression verification.
- Code coverage reports help identify potentially untested behavior.
- Future architectural refactoring can proceed with greater confidence.
- Contributors gain practical experience with professional testing tools and methodologies.

### Negative

- Additional testing dependencies and configuration must be maintained.
- Database integration tests require Docker.
- Integration tests introduce additional execution time and resource consumption.
- Concurrency tests require careful synchronization and transaction management.
- Test data isolation must be deliberately maintained.
- Architecture rules must evolve alongside approved architectural decisions.
- Coverage goals may introduce maintenance overhead if applied without appropriate judgment.
- Multiple testing approaches increase the initial learning requirements for contributors.

The additional testing investment is justified by the application's concurrency requirements, database-specific behavior, architectural boundaries, and anticipated future refactoring.

## Reconsideration Criteria

This decision may be reconsidered when:

- Test execution time significantly reduces development productivity.
- Integration tests become unreliable or difficult to reproduce.
- Docker availability creates substantial development or CI limitations.
- Architecture rules no longer reflect approved architectural boundaries.
- Coverage thresholds encourage low-value testing practices.
- New application features require additional testing approaches.
- Performance, scalability, or reliability requirements justify specialized testing infrastructure.

Future testing improvements may include:

- Enforced CI coverage thresholds.
- Mutation testing.
- Performance and load testing.
- Additional end-to-end testing.
- API contract testing for external consumers.
- Automated deployment and operational verification.

Changes to the testing strategy must preserve meaningful verification of application behavior, architectural boundaries, database integrity, and concurrency guarantees.

## Related Documentation

- [Software Requirements](../requirements.md)
- [Domain Model](../domain-model.md)
- [Backend Architecture](../architecture.md)
- [ADR-0001: Adopt a Hybrid Modular Monolith](0001-hybrid-modular-monolith.md)
- [ADR-0003: Adopt a Hybrid Domain and Persistence Entity Strategy](0003-domain-persistence-entity-strategy.md)
- [ADR-0004: Establish Application Ports and Dependency Boundaries](0004-application-ports-and-boundaries.md)
- [ADR-0005: Establish Transaction Management and Concurrency Control](0005-transactions-and-concurrency.md)
- [ADR-0006: Adopt Standardized API Error Handling](0006-api-error-handling.md)