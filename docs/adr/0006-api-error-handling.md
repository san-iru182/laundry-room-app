# ADR-0006: Adopt Standardized API Error Handling

## Status

Accepted

## Date

2026-12-28

## Context

The Laundry Room App must handle invalid requests, business rule violations, conflicting operations, missing resources, and unexpected infrastructure failures.

The backend contains both conventional layered and hexagonal feature modules. Despite their architectural differences, both features must provide consistent and predictable error responses to API consumers.

The error-handling strategy must preserve domain and application independence from HTTP-specific concerns while supporting meaningful error identification, transaction rollback, and application observability.

## Decision Drivers

- Provide consistent error responses across feature modules.
- Distinguish expected business failures from unexpected system failures.
- Preserve domain and application independence from HTTP.
- Support automatic transaction rollback when operations fail.
- Enable programmatic error handling by frontend consumers.
- Avoid duplicated exception-handling logic.
- Prevent exposure of sensitive implementation details.
- Adopt established HTTP standards where appropriate.
- Maintain compatibility with Spring Boot development conventions.

## Alternatives Considered

### Option A — Standard Java Exceptions

Use existing Java exception types, such as IllegalArgumentException and IllegalStateException, to represent application failures.

**Advantages**

- Minimal implementation complexity.
- No additional exception classes.
- Compatible with Spring exception and transaction handling.

**Disadvantages**

- Different business failures may share the same exception type.
- Difficult to distinguish expected business failures from programming errors.
- May encourage reliance on exception message strings.
- Provides less expressive failure semantics.

### Option B — Custom Unchecked Exceptions

Define domain-specific and application-specific unchecked exceptions representing meaningful business failures.

**Advantages**

- Provides expressive and distinguishable failure types.
- Supports centralized HTTP exception translation.
- Keeps failure semantics independent of HTTP.
- Integrates naturally with Spring transaction rollback behavior.
- Allows expected business failures to be distinguished from unexpected system failures.

**Disadvantages**

- Introduces additional exception classes.
- Requires consistent exception naming and organization.
- Expected failure types are not explicitly enforced through method signatures.
- Excessive exception specialization may introduce unnecessary complexity.

### Option C — Explicit Result Objects

Represent application outcomes using result objects that explicitly describe successful and unsuccessful operations.

**Advantages**

- Expected failure paths are represented in application contracts.
- Encourages explicit handling of unsuccessful operations.
- Avoids relying on exceptions for expected business outcomes.
- Can support exhaustive handling through Java sealed interfaces.

**Disadvantages**

- Introduces additional result types and handling logic.
- May increase complexity across application services and controllers.
- Requires explicit coordination with transaction rollback behavior.
- Provides less direct integration with conventional Spring exception handling.

## Decision

The application will adopt Option B: custom unchecked exceptions for meaningful domain and application failures.

Standard Java exceptions will remain appropriate for programming errors and applicable argument validation.

The same exception-handling conventions will apply across both feature modules.

### Validation Responsibilities

Validation will be distributed across architectural boundaries according to responsibility.

| Boundary | Responsibility |
|---|---|
| Web adapter | Request structure, required fields, data types, and basic input constraints |
| Application layer | Resource existence, use case preconditions, and cross-entity business rules |
| Domain layer | Entity configuration, lifecycle behavior, valid state transitions, and business invariants |

Jakarta Bean Validation will be used for HTTP request validation.

Application and domain correctness must not depend on validation having occurred at the HTTP boundary.

Validation rules should have a clear authoritative implementation. Validation at multiple boundaries is permitted when it serves distinct architectural responsibilities.

### Exception Organization

Domain exceptions will represent meaningful failures associated with domain behavior and invariant enforcement.

Application exceptions will represent meaningful failures associated with use case execution, resource retrieval, and cross-entity preconditions.

Potential exception types include:

- InvalidDurationException
- InvalidMachineConfigurationException
- SessionAlreadyClosedException
- ResourceNotFoundException
- MachineUnavailableException
- StaleSessionException
- InvalidOperationException

Exception classes will be introduced incrementally as required by implementation.

Feature-specific exceptions will remain within their respective feature packages. Only genuinely shared exceptions will reside in shared packages.

Domain and application exceptions must not contain HTTP status codes or depend on Spring Web.

### Centralized HTTP Exception Handling

HTTP exception translation will be centralized using Spring's `@RestControllerAdvice`.

The global exception handler will translate recognized domain and application failures into appropriate HTTP responses.

Controllers should not duplicate exception translation logic unless an operation has a justified, specialized handling requirement.

Unexpected failures will be translated into safe, generic error responses.

### Standardized Error Response Format

The application will use HTTP Problem Details, defined by RFC 9457, instead of introducing a proprietary general-purpose error response format.

Spring's ProblemDetail class will be used to construct standardized error responses.

Problem Details was selected over a custom error response DTO because it:

- Follows an established HTTP standard.
- Integrates with Spring's web infrastructure.
- Provides a consistent structure for communicating API failures.
- Supports application-specific extension fields.
- Reduces unnecessary custom error-handling infrastructure.

Application-specific error codes will allow frontend consumers to identify failures without interpreting human-readable messages.

A representative response is:

```json
{
  "type": "about:blank",
  "title": "Conflict",
  "status": 409,
  "detail": "The machine already has an active session.",
  "instance": "/api/machines/3/sessions",
  "code": "MACHINE_OCCUPIED",
  "requestId": "8c4d2a91"
}
```

The endpoint, error code, and extension fields are illustrative. Exact response contracts will be established during API design.

### HTTP Status Conventions

| HTTP Status | Intended Usage |
|---|---|
| 400 Bad Request | Malformed requests or invalid request fields |
| 404 Not Found | Requested resources do not exist |
| 409 Conflict | Operations conflict with current machine or session state |
| 500 Internal Server Error | Unexpected application failures |
| 503 Service Unavailable | Identifiable temporary infrastructure unavailability |

The use of HTTP 422 for semantic validation failures will be evaluated during API design.

Status codes will reflect the nature of the failure rather than the architectural layer in which the exception originated.

### Transaction Rollback

Custom business exceptions will extend RuntimeException directly or indirectly.

This allows meaningful application failures to participate in Spring's default unchecked-exception rollback behavior.

Exceptions must propagate outside transactional application methods when rollback is required.

Application services must not silently suppress exceptions in a manner that permits partially completed operations or inconsistent state to be committed.

Database integrity violations and concurrency-related infrastructure failures will be translated into meaningful application failures where appropriate.

Unexpected database failures must not automatically be treated as expected business conflicts.

### Error Logging and Request Correlation

Unexpected application failures should generally be logged once at an appropriate architectural boundary.

Expected business conflicts should not automatically produce ERROR-level logs or full stack traces.

Request identifiers will support correlation between API error responses and backend logs.

Error responses must not expose:

- Internal stack traces.
- Raw database statements.
- Database connection information.
- Credentials or secrets.
- Sensitive configuration details.
- Unnecessary internal implementation information.

Internal diagnostic information will remain within appropriately protected application logs.

## Consequences

### Positive

- Both feature modules expose consistent API error responses.
- Business failures are represented through meaningful exception types.
- Frontend consumers can programmatically distinguish failure conditions.
- Domain and application logic remain independent of HTTP-specific error representation.
- Centralized exception handling reduces duplicated controller logic.
- Unchecked exceptions integrate with Spring transaction rollback conventions.
- RFC 9457 provides a standardized and extensible error response structure.
- Request correlation improves troubleshooting capabilities.

### Negative

- Additional exception classes and handler mappings must be maintained.
- Unchecked exceptions do not make all possible failure outcomes explicit in method signatures.
- Exception translation must remain consistent as new features are introduced.
- Database and infrastructure failures require careful classification.
- Incorrect exception handling within transactional methods could undermine rollback guarantees.
- Additional web adapter tests are required to verify error response contracts.

## Reconsideration Criteria

This decision may be reconsidered when:

- The exception hierarchy becomes difficult to maintain.
- Application interfaces require more explicit failure contracts.
- Expected business failures become sufficiently complex to justify result objects.
- Additional inbound adapters require different failure-handling conventions.
- Frontend consumers require more detailed validation error information.
- Infrastructure failures require more specialized error classification.

Any replacement strategy must preserve consistent API behavior, meaningful failure identification, architectural dependency boundaries, and transaction guarantees.

Changes to existing error response contracts must account for compatibility with API consumers.

## Related Documentation

- [Software Requirements](../requirements.md)
- [Domain Model](../domain-model.md)
- [Backend Architecture](../architecture.md)
- [ADR-0004: Establish Application Ports and Dependency Boundaries](0004-application-ports-and-boundaries.md)
- [ADR-0005: Establish Transaction Management and Concurrency Control](0005-transactions-and-concurrency.md)
- [RFC 9457: Problem Details for HTTP APIs](https://www.rfc-editor.org/rfc/rfc9457.html)