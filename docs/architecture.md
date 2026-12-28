# Laundry Room App — Backend Architecture

## 1. Purpose

This document defines the backend software architecture for the Laundry Room App MVP.

The architecture is based on the established [Software Requirements](requirements.md) and [Domain Model](domain-model.md).

Its objectives are to:

- Establish clear component responsibilities and dependency boundaries.
- Support maintainable, testable, and incremental development.
- Preserve domain invariants and concurrency guarantees.
- Separate business behavior from infrastructure concerns.
- Support future functionality without unnecessary initial complexity.
- Provide practical experience with conventional layered architecture and hexagonal architecture.

## 2. Architectural Style

### 2.1 Deployment Architecture

The backend will be implemented as a modular monolith using Spring Boot and PostgreSQL.

The application will consist of a single deployable backend containing multiple logically separated feature modules.

Feature modules will maintain distinct responsibilities and dependency boundaries while sharing application infrastructure and a relational database.

Microservices, distributed transactions, and distributed coordination infrastructure are outside the MVP scope.

### 2.2 Hybrid Architecture

The application will adopt a hybrid architectural approach.

| Feature | Architectural Style |
|---|---|
| Laundry room | Conventional layered architecture |
| Laundry operations | Hexagonal architecture with selected framework dependencies |
| Shared infrastructure | Conventional Spring Boot infrastructure |

The laundry room feature primarily supports straightforward facility information retrieval and does not initially require extensive infrastructure abstraction.

The laundry operations feature contains more substantial business behavior, lifecycle management, and concurrency requirements. It will adopt explicit inbound and outbound ports, infrastructure adapters, and framework-independent domain entities.

This distinction allows architectural complexity to be selected according to feature requirements while providing experience with both approaches.

The laundry operations application layer will retain selected dependencies on Spring transaction management and SLF4J during the MVP.

A transition toward stronger framework independence may be evaluated after the MVP.

### 2.3 Architectural Principles

The architecture will prioritize:

- Separation of concerns.
- High cohesion and low coupling.
- Dependency inversion.
- Explicit application boundaries.
- Encapsulation of domain behavior.
- Deterministic testing.
- Incremental development.
- Avoidance of speculative abstractions.

## 3. Feature Organization

The application will use package-by-feature organization, with internal architectural layers where appropriate.

### 3.1 Laundry Room Feature

Responsible for:

- Representing laundry facilities.
- Retrieving laundry room information.
- Providing facility identifiers and location information.

The feature will use conventional controller, service, repository, and entity components.

### 3.2 Laundry Operations Feature

Responsible for:

- Machine configuration.
- Machine availability and status derivation.
- Laundry session lifecycle management.
- Community reporting and corrections.
- Machine maintenance reporting.
- Enforcement of machine and session business invariants.
- Coordination of concurrent machine modifications.

Machine and laundry session management will belong to the same feature because they share closely related business rules, lifecycle behavior, and transaction requirements.

### 3.3 Shared Infrastructure

The `common` package will contain genuinely shared components, such as common exceptions and HTTP error-handling infrastructure.

The root `config` package will contain application-wide configuration.

Feature-specific configuration will remain within its corresponding feature package.

Shared packages must not become repositories for unrelated feature-specific logic.

## 4. Package Organization

The proposed backend package structure is:

```text
com.laundryapp/
├── laundryroom/
│   ├── LaundryRoom.java
│   ├── LaundryRoomController.java
│   ├── LaundryRoomService.java
│   ├── LaundryRoomRepository.java
│   └── dto/
│       └── LaundryRoomResponse.java
│
├── laundry/
│   ├── domain/
│   │   ├── Machine.java
│   │   ├── LaundrySession.java
│   │   ├── MachineStatusResolver.java
│   │   ├── MachineType.java
│   │   ├── MachineStatus.java
│   │   ├── DurationMode.java
│   │   ├── ClosureReason.java
│   │   ├── SessionSource.java
│   │   └── exception/
│   │
│   ├── application/
│   │   ├── MachineQueryService.java
│   │   ├── LaundrySessionService.java
│   │   ├── MachineMaintenanceService.java
│   │   ├── command/
│   │   ├── result/
│   │   ├── exception/
│   │   └── port/
│   │       ├── in/
│   │       │   ├── MachineQueryUseCase.java
│   │       │   ├── LaundrySessionUseCase.java
│   │       │   └── MachineMaintenanceUseCase.java
│   │       └── out/
│   │           ├── MachineRepository.java
│   │           ├── LaundrySessionRepository.java
│   │           └── MachineStatusQuery.java
│   │
│   ├── adapter/
│   │   ├── in/
│   │   │   └── web/
│   │   │       ├── MachineController.java
│   │   │       ├── LaundrySessionController.java
│   │   │       ├── dto/
│   │   │       └── mapper/
│   │   └── out/
│   │       └── persistence/
│   │           ├── MachineRepositoryAdapter.java
│   │           ├── LaundrySessionRepositoryAdapter.java
│   │           ├── MachineStatusQueryAdapter.java
│   │           ├── entity/
│   │           ├── mapper/
│   │           └── repository/
│   │
│   └── config/
│       └── LaundryConfiguration.java
│
├── common/
│   ├── exception/
│   └── web/
│       ├── GlobalExceptionHandler.java
│       └── RequestCorrelationFilter.java
│
└── config/
    └── TimeConfiguration.java
```

The package structure is a design baseline rather than a requirement to create all listed classes and packages before implementation.

Components will be introduced incrementally as functionality is developed.

## 5. Component Responsibilities

### 5.1 Web Controllers

Controllers act as HTTP-facing entry points.

Their responsibilities include:

- Handling HTTP requests.
- Deserializing and validating request DTOs.
- Translating requests into application operations.
- Invoking application services or inbound ports.
- Mapping application results into response DTOs.
- Returning appropriate HTTP responses.

Controllers must not:

- Implement core business rules.
- Directly access repositories.
- Coordinate database transactions.
- Expose persistence entities as HTTP responses.

### 5.2 Application Services

Application services coordinate individual use cases.

Their responsibilities include:

- Retrieving relevant domain entities.
- Validating use case preconditions.
- Coordinating domain behavior.
- Establishing transaction boundaries.
- Coordinating concurrency control.
- Persisting domain changes.
- Constructing application results.

Application services must not depend directly on web controllers, HTTP DTOs, or concrete persistence adapters.

### 5.3 Domain Entities

The application will use a moderately rich domain model.

Domain entities encapsulate their state and enforce business invariants through meaningful domain operations.

The laundry operations domain will remain independent of Spring, JPA, HTTP, and logging infrastructure.

Domain entities must not directly access repositories or application services.

### 5.4 Persistence Adapters

Persistence adapters implement application-defined outbound ports.

Their responsibilities include:

- Retrieving persisted information.
- Mapping persistence entities into domain entities.
- Mapping domain changes into persistence entities.
- Executing persistence operations.
- Implementing required locking behavior.
- Supporting efficient database queries.

Persistence adapters must not duplicate domain business rules.

### 5.5 Persistence Entities

Persistence entities represent database-mapped information and support JPA requirements.

They are infrastructure representations and are not exposed through the laundry operations application ports or HTTP API.

### 5.6 Configuration Components

Configuration components are responsible for assembling application dependencies and registering application-wide or feature-specific beans.

## 6. Laundry Room Architecture

The laundry room feature will follow conventional layered architecture.

```mermaid
flowchart TD
    Controller[LaundryRoomController]
    Service[LaundryRoomService]
    Repository[LaundryRoomRepository]
    Entity[LaundryRoom]
    DB[(PostgreSQL)]

    Controller --> Service
    Service --> Repository
    Repository --> Entity
    Repository --> DB
```

The laundry room service will depend directly on its Spring Data JPA repository interface.

The `LaundryRoom` class will serve as both a domain representation and a JPA persistence entity.

A separate domain repository port, persistence adapter, and persistence entity are not required for this feature during the MVP.

The controller will translate returned information into HTTP response DTOs rather than serializing the JPA entity directly.

## 7. Laundry Operations Architecture

The laundry operations feature will follow Ports and Adapters principles.

### 7.1 Inbound Ports

Inbound ports define application use cases independently of HTTP and other external entry points.

| Port | Implementation |
|---|---|
| MachineQueryUseCase | MachineQueryService |
| LaundrySessionUseCase | LaundrySessionService |
| MachineMaintenanceUseCase | MachineMaintenanceService |

Web controllers will depend on inbound port interfaces rather than concrete service implementations.

### 7.2 Application Services

#### MachineQueryService

Responsible for:

- Retrieving machines and their active session information.
- Deriving machine statuses using the domain model.
- Constructing machine information results.

#### LaundrySessionService

Responsible for:

- Starting laundry sessions.
- Reporting machines empty.
- Adjusting remaining cycle time.
- Reporting cycle completion.
- Cancelling sessions.
- Coordinating session-related transactions and concurrency control.

#### MachineMaintenanceService

Responsible for:

- Reporting machines as broken.
- Restoring machines to operational condition.
- Cancelling active sessions when necessary.
- Coordinating maintenance-related transactions and concurrency control.

These services share domain entities and repository contracts but maintain distinct use case responsibilities.

### 7.3 Outbound Ports

Outbound ports define the infrastructure capabilities required by the application.

| Port | Responsibility |
|---|---|
| MachineRepository | Machine retrieval, persistence, and exclusive modification coordination |
| LaundrySessionRepository | Active session retrieval and session persistence |
| MachineStatusQuery | Consistent and efficient retrieval of machines with their active sessions |

These interfaces will be defined within the application layer.

They must not depend on Spring Data JPA, persistence entities, or database-specific APIs.

### 7.4 Repository Design

Repository contracts will expose operations required by the application rather than generic CRUD functionality.

A generic base repository and separate reader/writer interfaces will not be introduced during the MVP.

Repository methods and signatures will be finalized during database design and implementation.

### 7.5 Dependency Structure

```mermaid
flowchart TD
    Web[Web Adapters]

    subgraph Core[Application Core]
        Inbound[Inbound Ports]
        Services[Application Services]
        Domain[Domain Model]
        Outbound[Outbound Ports]
        Services -. implements .-> Inbound
        Services --> Domain
        Services --> Outbound
        Outbound --> Domain
    end

    subgraph Infrastructure[Persistence Infrastructure]
        Adapters[Persistence Adapters]
        Mappers[Persistence Mappers]
        Repositories[Spring Data Repositories]
        Entities[JPA Persistence Entities]
        Adapters --> Mappers
        Adapters --> Repositories
        Repositories --> Entities
        Mappers --> Entities
    end

    Web --> Inbound
    Adapters -. implements .-> Outbound
    Mappers --> Domain
```

Arrows represent source-code dependencies.

The application core defines the contracts implemented by infrastructure adapters.

## 8. Domain and Persistence Representations

The application will use a hybrid entity strategy.

| Feature | Domain Representation | Persistence Representation |
|---|---|---|
| Laundry room | LaundryRoom | Same JPA-annotated class |
| Laundry operations | Plain Java domain entities | Separate JPA persistence entities |

The laundry operations feature will maintain separate domain and persistence representations for `Machine` and `LaundrySession`.

Persistence mappers will translate between these representations.

Domain entities will reference associated entities through identifiers where appropriate, avoiding dependencies on JPA-managed relationships.

Domain entity reconstitution must preserve valid persisted state without bypassing required invariants.

Changes made to separate domain entities must be explicitly persisted through repository ports.

Persistence adapters must correctly handle generated identifiers, updates to existing records, and managed JPA entity state.

## 9. Dependency Injection

Constructor injection will be used throughout the application.

Required dependencies should be explicit and declared final where appropriate.

### 9.1 Component Registration

| Component | Registration Strategy |
|---|---|
| Laundry room service | Spring component discovery |
| Laundry room repository | Spring Data registration |
| Laundry operations application services | Explicit bean registration |
| Web controllers | Spring component discovery |
| Persistence adapters | Spring component discovery |
| Persistence repositories | Spring Data registration |
| Mappers | Explicit registration or component discovery as appropriate |
| Domain entities | Direct construction |

The laundry operations feature will use a configuration class to assemble application services and their dependencies.

The domain model will not require a Spring application context.

### 9.2 Time Dependency

Time-dependent application services will receive an injectable `java.time.Clock`.

The default application clock will use UTC.

Application services will obtain the current time and pass it to domain operations.

Domain entities will not independently retrieve the system time.

Tests may provide fixed or controlled clocks to ensure deterministic behavior.

## 10. DTOs and Application Boundaries

### 10.1 HTTP DTOs

HTTP request and response DTOs will represent the external API contract.

Persistence entities must not be directly serialized as API responses.

### 10.2 Application Commands and Results

The laundry operations feature will define application-specific commands and results independently of HTTP DTOs.

Commands will represent inputs to mutation use cases.

Application results will represent information returned by use cases.

Simple operations may accept individual arguments rather than introducing unnecessary command or query classes.

### 10.3 Object Representation Flow

```mermaid
flowchart TD
    A[HTTP Request DTO]
    B[Application Command]
    C[Application Service]
    D[Domain Entities]
    E[Application Result]
    F[HTTP Response DTO]

    A --> B
    B --> C
    C --> D
    D --> C
    C --> E
    E --> F
```

The application layer must not import HTTP request or response DTOs.

### 10.4 DTO Implementation

Java records will be preferred for DTOs, commands, and application results.

Mapping will initially be implemented manually.

Mapping frameworks may be introduced later if mapping complexity justifies their use.

The use of commands and queries does not imply adoption of a full CQRS architecture.

## 11. Architectural Dependency Rules

The following rules will guide implementation:

- Controllers must invoke application services or inbound ports.
- Controllers must not directly access repositories.
- Laundry operations domain entities must not depend on application services or adapters.
- Laundry operations domain entities must not depend on Spring, JPA, or logging frameworks.
- Laundry operations application services must depend on application-defined repository ports rather than persistence implementations.
- Persistence adapters must implement application-defined outbound contracts.
- Application services must not import HTTP DTOs.
- Persistence entities must remain within the persistence infrastructure of the laundry operations feature.
- Feature modules must avoid circular dependencies.
- Cross-feature interactions must occur through explicitly defined contracts when required.
- Shared infrastructure must not depend on unrelated feature internals, except at intentional integration points such as global exception handling and application configuration.

The laundry room feature intentionally permits direct Spring Data dependencies and JPA-annotated domain entities.

Spring transaction annotations and direct SLF4J usage are intentionally permitted in laundry operations application services during the MVP.

## 12. Validation and Exception Handling

### 12.1 Validation Responsibilities

Validation will occur at three primary boundaries.

| Boundary | Responsibility |
|---|---|
| Web adapter | Request structure, required fields, and basic input constraints |
| Application layer | Resource existence, operation preconditions, and cross-entity rules |
| Domain layer | Entity state, lifecycle behavior, and business invariants |

Jakarta Bean Validation will be used for HTTP request validation.

Domain correctness must not depend on HTTP validation having occurred.

### 12.2 Exception Strategy

Meaningful business failures will be represented using custom unchecked exceptions.

Standard Java exceptions will remain appropriate for programming errors and applicable argument validation.

Domain and application exceptions must not depend on HTTP status codes or Spring Web.

Feature-specific exceptions will remain within their corresponding feature packages.

Genuinely shared exceptions may reside in shared infrastructure.

### 12.3 HTTP Error Handling

A global exception handler implemented using `@RestControllerAdvice` will translate application failures into appropriate HTTP responses.

The application will use RFC 9457 Problem Details for standardized API error responses.

Application-specific error codes will allow clients to identify failures without interpreting human-readable messages.

Request identifiers may be included to support troubleshooting.

General response conventions include:

| Status | Purpose |
|---|---|
| 400 | Malformed or invalid requests |
| 404 | Requested resource does not exist |
| 409 | Operation conflicts with current machine or session state |
| 500 | Unexpected application failures |
| 503 | Identifiable temporary infrastructure unavailability |

The distinction between HTTP 400 and 422 for semantic validation errors will be finalized during API design.

Internal stack traces, database statements, credentials, and other sensitive implementation details must not be exposed through API responses.

## 13. Transactions and Concurrency

### 13.1 Transaction Boundaries

Application services will establish transaction boundaries using Spring's `@Transactional` annotation.

Mutation operations will execute within read-write transactions.

Query operations will use read-only transactions where appropriate.

Transactions will encompass complete application use cases rather than individual repository operations.

Controllers must not be responsible for transaction management.

### 13.2 Pessimistic Machine-Level Locking

All machine and session mutations must follow a consistent locking protocol.

A mutation will:

1. Begin a transaction.
2. Acquire a pessimistic write lock on the relevant machine.
3. Retrieve the current active session.
4. Obtain the current time.
5. Validate operation preconditions.
6. Execute domain behavior.
7. Persist domain changes.
8. Construct the application result.
9. Commit the transaction and release the lock.

The application service will determine when locking is required.

The persistence adapter will determine how the required locking behavior is implemented.

The machine repository port will expose an explicit exclusive retrieval capability.

Transactions must remain short-lived and must not wait for user input or perform unnecessary external network operations.

### 13.3 Database Integrity

PostgreSQL will independently enforce critical persistence invariants where possible.

A partial unique index will ensure that each machine has at most one active session.

Additional foreign key, nullability, and check constraints will be established during database design.

Application-level validation and database constraints will complement one another.

### 13.4 Atomic Operations

Operations involving multiple related changes must complete atomically.

Reporting a machine as broken must cancel any active session and update the machine's operational condition within the same transaction.

Unchecked exceptions must propagate out of transactional application methods when rollback is necessary.

Exceptions must not be silently suppressed in a manner that permits inconsistent state to be committed.

### 13.5 Stale Session Requests

Session-specific mutation requests must identify their intended active session.

The application service must reject a mutation when the supplied session identifier does not match the current active session.

Additional stale-update protection for modifications to the same session and maintenance reports will be evaluated during API design.

### 13.6 Consistent Machine Status Queries

Machine information and active session information must be retrieved from a consistent database snapshot.

The `MachineStatusQuery` outbound port will support efficient retrieval of these related records through a single database query.

The application and domain model will remain responsible for deriving machine status.

Status calculation rules must not be duplicated in SQL.

Machine listing operations should avoid N+1 database queries.

### 13.7 Isolation Level

The application will use PostgreSQL's default READ COMMITTED isolation level for normal operations, combined with explicit pessimistic locking for mutations.

Read-only transactions alone do not guarantee consistent snapshots across multiple queries at this isolation level.

Specialized query design will address machine status retrieval consistency.

## 14. Logging and Observability

### 14.1 Logging Technologies

The application will use SLF4J as its logging abstraction and Logback as its logging implementation.

Application services may use SLF4J directly.

A custom logging port will not be introduced during the MVP.

### 14.2 Logging Responsibilities

| Component | Responsibility |
|---|---|
| HTTP filter | Request correlation and request lifecycle information |
| Controllers | Necessary request-specific diagnostic information |
| Application services | Significant business operations and outcomes |
| Pure domain entities | No logging dependencies |
| Persistence adapters | Infrastructure diagnostics |
| Global exception handler | Unexpected failure reporting |

Unexpected exceptions should generally be logged once at an appropriate boundary.

Expected business conflicts must not automatically be treated as unexpected server errors.

Definitive success events must reflect successful transaction completion rather than merely pending database modifications.

### 14.3 Logging Levels

| Level | Intended Use |
|---|---|
| TRACE | Detailed execution diagnostics |
| DEBUG | Development and troubleshooting information |
| INFO | Significant application events |
| WARN | Recoverable but concerning conditions |
| ERROR | Unexpected failures requiring investigation |

Logging configuration may vary by environment.

Human-readable output will be preferred during local development.

Structured JSON output will be preferred in production.

### 14.4 Request Correlation

A servlet filter will generate a request identifier for incoming requests.

The identifier will be:

- Added to the logging context using MDC.
- Included in relevant log entries.
- Returned through an HTTP response header.
- Included in error responses where appropriate.
- Removed from the logging context after request processing.

### 14.5 Health and Metrics

Spring Boot Actuator and Micrometer will provide basic operational monitoring.

Initial monitoring will include:

- Application health.
- HTTP request counts.
- HTTP request duration.
- HTTP error responses.
- Database connection pool metrics.
- JVM resource metrics.

Custom business metrics may be introduced when useful.

High-cardinality identifiers such as request IDs and session IDs must not be used as metric labels.

Operational endpoints must not expose sensitive application details publicly.

Prometheus, Grafana, distributed tracing, centralized cloud logging, and automated alerting will be evaluated during later development or deployment phases.

## 15. Testing Architecture

### 15.1 Testing Strategy

The application will follow a testing pyramid approach consisting of:

- Focused domain and application unit tests.
- Web adapter and persistence component tests.
- Database and full application integration tests.
- A smaller number of end-to-end tests.

Test selection will prioritize meaningful behavior and risk rather than fixed test-count ratios.

### 15.2 Testing Technologies

| Technology | Purpose |
|---|---|
| JUnit Jupiter | Test execution |
| AssertJ | Test assertions |
| Mockito | Test doubles and interaction verification |
| Spring Boot Test | Application integration testing |
| MockMvc | HTTP adapter testing |
| Testcontainers | Disposable PostgreSQL integration databases |
| ArchUnit | Architectural dependency verification |
| JaCoCo | Code coverage measurement |
| Maven Surefire | Unit and focused component test execution |
| Maven Failsafe | Integration test execution |

Dependencies and compatible versions will be established during implementation.

### 15.3 Domain Unit Tests

Domain tests must execute without requiring Spring or PostgreSQL.

Tests will verify:

- Machine configuration and duration resolution.
- Machine status derivation.
- Session creation and reconstitution.
- Session closure and cancellation.
- Time corrections.
- Timestamp boundaries.
- Valid and invalid domain state transitions.

Parameterized tests should be used when they improve clarity and coverage of related scenarios.

### 15.4 Application Service Tests

Application services will be tested using repository test doubles, real domain entities, and controlled clocks.

Tests will verify use case coordination, precondition validation, persistence requests, and appropriate exception behavior.

Mock-based tests will not be considered sufficient evidence of database locking or transaction correctness.

### 15.5 Persistence Integration Tests

Persistence tests will use real PostgreSQL 17 instances managed through Testcontainers.

Production-equivalent Flyway migrations will establish the integration test schema.

Tests will verify:

- Persistence mappings.
- Repository adapter behavior.
- Entity reconstitution.
- Generated identifiers and updates.
- Database constraints.
- Specialized machine status queries.
- Transaction and locking behavior.

H2 will not be used as a substitute for PostgreSQL-specific integration testing.

### 15.6 Concurrency and Transaction Tests

Integration tests must verify:

- Exactly one successful session creation when concurrent requests target the same available machine.
- Successful session creation on different machines.
- Consistency when session creation and maintenance reporting occur concurrently.
- Prevention of multiple session closures.
- Rejection of stale session-specific mutations.
- Atomic rollback when maintenance operations fail.
- Rejection of duplicate active sessions by database constraints.
- Consistent machine and active session retrieval.

Concurrency tests will use independent transactions and controlled synchronization.

Tests must not rely exclusively on arbitrary sleep durations to establish execution order.

### 15.7 Web Adapter Tests

MockMvc tests will verify:

- Request routing.
- Request deserialization.
- Input validation.
- Command mapping.
- Response serialization.
- HTTP status conventions.
- Problem Details responses.
- Request correlation behavior.

Inbound ports may be mocked to isolate web adapter behavior.

### 15.8 Architecture Tests

ArchUnit will enforce established architectural dependency rules.

Architecture tests must account for the application's hybrid design.

Rules applicable to the framework-independent laundry operations domain must not incorrectly prohibit intentional JPA and Spring dependencies within the laundry room feature.

### 15.9 Code Coverage

JaCoCo will generate coverage reports.

Initial coverage goals are:

| Component | Target |
|---|---|
| Pure domain logic | At least 90% branch coverage |
| Application services | At least 80% branch coverage |
| Overall backend | At least 80% line coverage |
| Critical domain invariants | Explicit behavioral test coverage |

Coverage targets are initial engineering goals rather than mandatory CI thresholds.

Coverage enforcement may be introduced after a meaningful implementation baseline has been established.

Coverage percentages must not replace meaningful assertions or behavioral verification.

### 15.10 Test Organization and Execution

Test packages will generally mirror production feature packages.

Unit, architecture, and focused component tests will use the `*Test.java` naming convention.

Database and full application integration tests will use the `*IT.java` naming convention.

Maven Surefire will execute the fast test suite.

Maven Failsafe will execute integration tests during the verification lifecycle.

Development commands:

```powershell
.\mvnw.cmd test
.\mvnw.cmd clean verify
```

The complete verification lifecycle will be executed through GitHub Actions.

CI database configuration may be simplified after Testcontainers has been established and existing database-dependent tests have been migrated.

### 15.11 Development Testing Practices

Test-driven development will be encouraged for domain behavior and application use cases.

Testing infrastructure will be introduced incrementally alongside feature implementation.

## 16. Development Conventions

Backend implementation should proceed through small vertical slices that deliver complete functionality across the necessary architectural components.

Classes, interfaces, and infrastructure must not be introduced solely because they appear in the proposed architecture diagram.

Each abstraction should serve an established requirement, meaningful architectural boundary, or explicit educational objective.

Implementation changes should include relevant automated tests and documentation updates.

Architectural deviations should be evaluated and documented when significant.

## 17. Deferred Architectural Improvements

The following improvements may be evaluated after the MVP:

- Fully framework-independent application services.
- Transactional decorators implementing inbound ports.
- Conversion of the laundry room feature toward Ports and Adapters.
- Alternative persistence abstractions.
- Additional architectural boundary enforcement.
- Domain events when justified by notifications or integrations.
- External monitoring infrastructure.
- Distributed tracing.
- Advanced performance and load testing.

These improvements are not prerequisites for delivering the MVP.

Future refactoring must preserve public API behavior, domain invariants, transaction guarantees, and existing application functionality.

## 18. Open Design Questions

The following details remain to be resolved during database design, API design, or implementation:

- Identifier data types and generation strategies.
- Database schema and persistence mappings.
- Exact application port method signatures.
- Machine numbering and uniqueness constraints.
- Cross-feature resource existence validation.
- Database lock timeout and conflict handling.
- Translation of database integrity violations into application errors.
- Same-session stale update protection.
- Stale maintenance report protection.
- Exact HTTP endpoint contracts and response fields.
- Detailed error codes and validation response formats.
- Transaction-aware logging implementation.
- Test dependency versions and configuration.
- Measurable performance requirements.

## 19. Architecture Decision Records

Significant architectural decisions will be documented separately using Architecture Decision Records.

The ADRs will capture decision context, alternatives considered, selected approaches, and consequences.

This architecture document describes the current intended system structure, while ADRs preserve the reasoning behind important architectural decisions.

Significant architectural decisions are documented separately using [Architecture Decision Records](adr/README.md).