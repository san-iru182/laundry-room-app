# ADR-0005: Establish Transaction Management and Concurrency Control

## Status

Accepted

## Date

2026-12-28

## Context

The Laundry Room App supports community-maintained reporting of machine availability, laundry sessions, and machine operational conditions.

Multiple users may interact with the same machine concurrently. Without appropriate concurrency control, simultaneous operations could violate business invariants or produce inconsistent persisted state.

The application must preserve several critical invariants:

- A machine may have at most one active laundry session.
- A non-operational machine cannot have an active laundry session.
- Closed sessions cannot be modified or reopened through normal domain operations.
- Reporting a machine as broken must atomically cancel any active session.
- Stale session requests must not modify newer sessions.

Machine status is derived from the machine's operational condition, active session information, and current time. Therefore, retrieving machine and session information from inconsistent database snapshots may produce incorrect status information.

A transaction and concurrency strategy is required to preserve these guarantees while supporting efficient machine status retrieval and future application deployment.

## Decision Drivers

- Preserve domain invariants under concurrent operations.
- Guarantee atomicity of related machine and session modifications.
- Prevent duplicate active sessions.
- Prevent conflicting or unintended session modifications.
- Support multiple backend instances sharing a database.
- Minimize unnecessary contention between unrelated machines.
- Support efficient and consistent machine status retrieval.
- Maintain compatibility with the established hybrid architecture.
- Avoid unnecessary distributed coordination infrastructure.
- Enable meaningful concurrency and transaction integration testing.

## Alternatives Considered

### Option A — Application-Level Synchronization

Use Java synchronization mechanisms, such as synchronized methods or explicit locks, to coordinate concurrent machine and session modifications.

**Advantages**

- Familiar concurrency mechanisms.
- Relatively straightforward implementation within a single application instance.
- Does not require explicit database locking queries.

**Disadvantages**

- Locks are local to an individual application process.
- Does not coordinate modifications across multiple backend instances.
- Requires careful management of locks shared across application services.
- Does not independently enforce database integrity.
- May introduce unnecessary contention if locking granularity is too broad.

### Option B — Optimistic Database Locking

Use version-based concurrency control to detect conflicting modifications.

Concurrent operations may proceed without acquiring exclusive locks in advance. Conflicting updates are detected when persisted.

**Advantages**

- Reduces explicit locking when concurrent modifications are infrequent.
- Supports concurrent access without immediately blocking competing transactions.
- Provides established integration with JPA version management.

**Disadvantages**

- Conflicting operations require rejection or retry handling.
- Cross-entity invariants require additional coordination.
- Creating or modifying a laundry session does not necessarily update the associated machine record.
- A version field on the machine alone would not automatically prevent duplicate active sessions.
- Requires careful design of version changes across related operations.

### Option C — Pessimistic Machine-Level Locking

Acquire an exclusive database lock on the relevant machine before performing any machine or session mutation.

Competing transactions targeting the same machine must wait until the existing transaction completes before proceeding.

**Advantages**

- Provides a straightforward coordination mechanism for cross-entity invariants.
- Allows competing operations to validate against the latest committed state after acquiring the lock.
- Coordinates modifications across backend instances sharing PostgreSQL.
- Supports atomic machine and session operations.
- Allows operations targeting different machines to proceed concurrently.

**Disadvantages**

- Concurrent operations targeting the same machine may experience blocking.
- Long-running transactions may increase contention.
- Lock timeouts and deadlocks require appropriate handling.
- All mutation operations must consistently follow the locking protocol.
- Requires integration testing against the actual database technology.

### Option D — Serializable Transactions

Use serializable transaction isolation to detect execution patterns that cannot be represented as a valid serial ordering.

**Advantages**

- Provides strong transaction isolation guarantees.
- Can protect complex interactions involving multiple records and queries.
- Reduces dependence on manually coordinating individual locking operations.

**Disadvantages**

- Serialization failures require appropriate transaction retry handling.
- Introduces broader transaction isolation requirements.
- May increase implementation and operational complexity.
- Provides stronger isolation than necessary for the currently identified machine-level coordination requirements.

## Decision

The application will adopt Option C: pessimistic machine-level database locking combined with transactional application services and database integrity constraints.

### Transaction Boundaries

Spring's `@Transactional` annotation will establish transaction boundaries at the application service layer.

Transactions will encompass complete application use cases rather than individual repository operations.

| Application Service | Transaction Strategy |
|---|---|
| LaundryRoomService | Read-only where appropriate |
| MachineQueryService | Read-only |
| LaundrySessionService | Read-write |
| MachineMaintenanceService | Read-write |

Controllers will not coordinate database transactions.

Persistence operations participating in a use case must execute within the same transaction when atomicity is required.

PostgreSQL's default READ COMMITTED isolation level will be used for normal operations, combined with explicit pessimistic locking for mutations.

### Machine-Level Locking Protocol

All operations that modify a machine or its active laundry session must follow a consistent locking protocol.

A mutation will:

1. Begin a transaction.
2. Acquire a pessimistic write lock on the relevant machine.
3. Retrieve the current active laundry session, if one exists.
4. Obtain the current time using the application clock.
5. Validate operation preconditions.
6. Execute the required domain behavior.
7. Persist modified domain state.
8. Construct the application result.
9. Commit the transaction and release the lock.

The locking protocol applies to:

- Starting a laundry session.
- Reporting a machine empty.
- Adjusting remaining cycle time.
- Reporting cycle completion.
- Cancelling a laundry session.
- Reporting a machine as broken.
- Restoring a machine to operational condition.

Locks will be acquired at the individual machine level rather than the laundry room or application level.

Transactions must remain short-lived and must not wait for user input or perform unnecessary external network operations.

### Architectural Responsibility

The application service will determine when exclusive modification coordination is required.

The MachineRepository outbound port will expose an explicit retrieval operation that guarantees exclusive coordination for the relevant machine within an active transaction.

The persistence adapter will implement this capability using JPA pessimistic locking and PostgreSQL row-level locks.

Application services will not depend directly on SQL statements, JPA lock modes, or concrete persistence implementations.

A separate concurrency coordination port will not be introduced during the MVP because the required locking capability can be expressed through the existing machine repository contract.

### Database Integrity Constraints

Critical persistence invariants will also be enforced directly by PostgreSQL where possible.

A partial unique index will enforce the restriction that each machine may have at most one active laundry session.

The proposed index is:

```sql
CREATE UNIQUE INDEX uq_machine_active_session
ON laundry_session (machine_id)
WHERE closed_at IS NULL;
```

The final table, column, and index names will be established during database design.

Additional foreign key, nullability, and check constraints will be introduced where appropriate.

Database constraints provide an additional layer of protection against invalid persisted state, but do not replace application-level validation or the machine-level locking protocol.

In particular, the restriction that non-operational machines cannot have active sessions requires coordinated application behavior across machine and session records.

### Atomic Maintenance Operations

Reporting a machine as broken must:

- Acquire the machine's write lock.
- Cancel any existing active laundry session.
- Mark the machine as non-operational.
- Persist both changes within the same transaction.

If either modification fails, the transaction must roll back rather than commit partially updated state.

Unchecked exceptions must propagate outside transactional application methods when rollback is required.

Exceptions must not be silently suppressed in a manner that allows inconsistent state to be committed.

### Stale Session Request Protection

Session-specific mutations must identify the intended active laundry session.

The application service must verify that the supplied session identifier matches the machine's current active session after acquiring the machine lock.

If the identifiers do not match, the operation must be rejected.

This prevents outdated client requests from accidentally modifying or closing a newer session.

Session identity validation does not independently prevent conflicting edits to the same active session or stale maintenance reports.

Additional stale-update protection will be evaluated during API design.

### Consistent Machine Status Retrieval

Machine status depends on information from both machine and active session records.

Under READ COMMITTED isolation, separate database queries within the same transaction may observe different committed snapshots.

Therefore, a read-only transaction alone is insufficient to guarantee consistent retrieval of related machine and session information.

A dedicated MachineStatusQuery outbound port will support efficient retrieval of machine and active session information through a single database query.

The persistence adapter will retrieve the required information from a consistent statement-level snapshot.

The application and domain model will remain responsible for deriving machine status.

Machine status calculation rules must not be duplicated within SQL queries.

This approach was selected over:

- Querying active sessions individually for each machine.
- Retrieving machines and sessions through separate queries without additional snapshot protection.
- Acquiring pessimistic locks during ordinary status retrieval.
- Increasing isolation to REPEATABLE READ solely for multi-query machine status retrieval.

The dedicated query port will also help avoid N+1 query behavior during periodic frontend polling.

The exact query and persistence mapping will be established during database design and implementation.

### Deferred Transactional Decorators

Application services will retain Spring's transaction annotations during the MVP.

A future hexagonal architecture refactoring may introduce transactional decorators implementing the existing inbound ports.

These decorators would establish transaction boundaries outside the application service implementations.

This approach may provide stronger framework independence while preserving existing application contracts.

Transactional decorators are not required for the MVP.

## Consequences

### Positive

- Concurrent mutations targeting the same machine follow a consistent coordination mechanism.
- Related machine and session changes can be committed atomically.
- Critical domain invariants are protected through application validation and database constraints.
- Database locking coordinates modifications across backend instances.
- Mutations targeting different machines can proceed concurrently.
- Session identity validation prevents unintended modification of newer sessions.
- Machine status retrieval avoids combining incompatible database snapshots.
- Specialized retrieval reduces unnecessary database queries.
- Concurrency and transaction behavior can be verified through PostgreSQL integration tests.
- The architecture provides a foundation for future transactional decorator refactoring.

### Negative

- Concurrent operations targeting the same machine may experience lock contention.
- All mutation operations must consistently follow the established locking protocol.
- Database lock timeouts, deadlocks, and integrity violations require appropriate error handling.
- Persistence adapters must correctly preserve transaction participation and locking behavior.
- PostgreSQL-specific constraints increase dependence on the selected database technology.
- A dedicated machine status query port introduces an additional interface and adapter.
- Transaction and concurrency integration tests require more infrastructure than isolated unit tests.
- Application services retain a dependency on Spring transaction management during the MVP.

## Verification Strategy

The selected strategy must be verified through automated integration tests using real PostgreSQL instances.

Required scenarios include:

- Concurrent session creation targeting the same machine.
- Concurrent session creation targeting different machines.
- Concurrent session creation and broken-machine reporting.
- Concurrent session closure attempts.
- Rejection of mutations targeting outdated session identifiers.
- Atomic rollback of failed maintenance operations.
- Database rejection of duplicate active sessions.
- Consistent retrieval of machine and active session information.

Mock-based application tests may verify that locking operations are requested, but they cannot independently establish that database locking and transaction guarantees are correct.

Concurrency tests must use independent transactions, controlled synchronization, and bounded execution timeouts.

## Reconsideration Criteria

This decision may be reconsidered when:

- Machine-level lock contention causes measurable performance degradation.
- Transaction durations become difficult to control.
- Lock timeouts or deadlocks occur frequently.
- New operations require coordinated modifications across multiple machines.
- Database or deployment architecture changes significantly.
- Optimistic locking provides measurable benefits without weakening domain guarantees.
- Application requirements justify stronger stale-update protection.
- Machine status query requirements become substantially more complex.
- A post-MVP architectural refactoring evaluates transactional decorators.

Any replacement strategy must preserve established domain invariants, atomicity requirements, concurrency guarantees, and public application behavior.

Changes to the concurrency strategy must be supported by integration tests and, where appropriate, measured performance evidence.

## Related Documentation

- [Software Requirements](../requirements.md)
- [Domain Model](../domain-model.md)
- [Backend Architecture](../architecture.md)
- [ADR-0001: Adopt a Hybrid Modular Monolith](0001-hybrid-modular-monolith.md)
- [ADR-0003: Adopt a Hybrid Domain and Persistence Entity Strategy](0003-domain-persistence-entity-strategy.md)
- [ADR-0004: Establish Application Ports and Dependency Boundaries](0004-application-ports-and-boundaries.md)