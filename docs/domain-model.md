# Laundry Room App — Domain Model

## 1. Purpose

This document defines the core domain concepts, entity relationships, business invariants, lifecycle behavior, and concurrency requirements of the Laundry Room App.

The domain model is based on the MVP requirements defined in [requirements.md](requirements.md).

The software components and architectural boundaries responsible for implementing this domain model are defined in the [Backend Architecture](architecture.md).

Its objectives are to:

- Establish a consistent representation of laundry machine usage.
- Encapsulate domain-specific behavior and business rules.
- Prevent inconsistent machine and session state.
- Support community-maintained reporting.
- Provide a foundation for backend architecture, database design, and API design.
- Accommodate future functionality without unnecessary initial complexity.

## 2. Domain Modeling Approach

The application will use a moderately rich domain model.

Domain entities encapsulate behavior associated with their internal state and enforce their own invariants. Application services coordinate use cases involving multiple entities, repositories, and transactions.

The application will adopt relevant Domain-Driven Design principles without introducing unnecessary architectural abstractions.

## 3. Core Domain Entities

### 3.1 LaundryRoom

Represents a shared laundry facility containing washers and dryers.

#### Attributes

| Attribute | Description |
|---|---|
| id | Unique laundry room identifier. |
| name | Display name of the laundry room. |
| building | Building containing the laundry room. |
| floor | Floor on which the laundry room is located. |

#### Responsibilities

- Identify a laundry facility.
- Associate machines with a physical location.

The MVP will expose a single laundry room while allowing the underlying domain model to accommodate multiple rooms.

### 3.2 Machine

Represents an individual physical washer or dryer.

#### Attributes

| Attribute | Description |
|---|---|
| id | Unique machine identifier. |
| roomId | Identifier of the associated laundry room. |
| machineNumber | Machine identifier recognizable to users. |
| type | Physical machine type. |
| durationMode | Method used to determine cycle duration. |
| defaultDurationMinutes | Configured cycle duration, when applicable. |
| operational | Whether the machine is reported operational. |

#### Responsibilities

- Represent a physical laundry machine.
- Maintain valid machine configuration.
- Determine an initial cycle duration according to its duration mode.
- Maintain the machine's reported operational condition.

Machine availability status is derived rather than stored directly.

### 3.3 LaundrySession

Represents a reported period of laundry machine occupancy.

A session begins when machine usage is reported and remains active until the machine is reported empty or the session is cancelled.

Estimated cycle completion does not close the session.

#### Attributes

| Attribute | Description |
|---|---|
| id | Unique laundry session identifier. |
| machineId | Identifier of the associated machine. |
| startedAt | Reported session start timestamp. |
| expectedEndAt | Estimated cycle completion timestamp. |
| closedAt | Session closure timestamp, null while active. |
| closureReason | Reason for session closure, null while active. |
| source | Source of the session report. |

#### Responsibilities

- Represent an individual reported use of a machine.
- Maintain valid session timestamps.
- Track estimated cycle completion.
- Support corrections to remaining cycle duration.
- Manage normal and abnormal session closure.
- Protect session lifecycle invariants.

## 4. Entity Relationships

| Relationship | Cardinality |
|---|---|
| LaundryRoom to Machine | One-to-many |
| Machine to LaundryRoom | Many-to-one |
| Machine to LaundrySession | One-to-many |
| LaundrySession to Machine | Many-to-one |
| Machine to active LaundrySession | One-to-zero-or-one |

Every machine belongs to exactly one laundry room.

Every laundry session belongs to exactly one machine.

A machine may have multiple historical sessions but at most one active session.

The MVP does not associate sessions with persisted user identities because machine reporting is community-maintained and does not require authentication.

## 5. Domain Enumerations

### 5.1 MachineType

| Value | Description |
|---|---|
| WASHER | Washing machine. |
| DRYER | Drying machine. |

### 5.2 DurationMode

| Value | Description |
|---|---|
| FIXED | Uses a configured fixed cycle duration. |
| MANUAL | Requires a user-provided cycle duration. |
| ESTIMATED | Uses a configured default estimate with an optional user override. |

### 5.3 MachineStatus

| Value | Description |
|---|---|
| AVAILABLE | Machine is reported operational and empty. |
| IN_USE | Machine has an active session whose expected completion time has not been reached. |
| DONE | Machine has an active session whose expected completion time has been reached. |
| OUT_OF_SERVICE | Machine is reported broken or otherwise unusable. |

### 5.4 ClosureReason

| Value | Description |
|---|---|
| EMPTIED | Session ended because the machine was reported empty. |
| CANCELLED | Session ended because it was invalid, interrupted, or otherwise cancelled. |

### 5.5 SessionSource

| Value | Description |
|---|---|
| MANUAL | Session originated from a user report. |
| AUTOMATIC | Session originated from automatic machine detection. Reserved for future functionality. |

All sessions created in the MVP will have a manual source.

## 6. Domain Model Diagram

```mermaid
classDiagram
direction TB

class LaundryRoom {
    id
    name
    building
    floor
}

class Machine {
    id
    roomId
    machineNumber
    type
    durationMode
    defaultDurationMinutes
    operational
    resolveDuration()
    reportBroken()
    restore()
}

class LaundrySession {
    id
    machineId
    startedAt
    expectedEndAt
    closedAt
    closureReason
    source
    isActive()
    close()
    adjustRemainingTime()
    reportCycleFinished()
}

class MachineType {
    <<enumeration>>
    WASHER
    DRYER
}

class DurationMode {
    <<enumeration>>
    FIXED
    MANUAL
    ESTIMATED
}

class MachineStatus {
    <<enumeration>>
    AVAILABLE
    IN_USE
    DONE
    OUT_OF_SERVICE
}

class ClosureReason {
    <<enumeration>>
    EMPTIED
    CANCELLED
}

class SessionSource {
    <<enumeration>>
    MANUAL
    AUTOMATIC
}

class MachineStatusResolver {
    resolveStatus()
}

LaundryRoom "1" -- "0..*" Machine : contains
Machine "1" -- "0..*" LaundrySession : has
Machine --> MachineType
Machine --> DurationMode
LaundrySession --> ClosureReason
LaundrySession --> SessionSource

MachineStatusResolver ..> Machine
MachineStatusResolver ..> LaundrySession
MachineStatusResolver ..> MachineStatus
```

The diagram represents conceptual domain responsibilities rather than finalized Java implementation details.

## 7. Machine Status Derivation

Machine status is calculated from:

- The machine's operational condition.
- The existence of an active laundry session.
- The active session's expected completion timestamp.
- The current time.

The status determination rules are evaluated in the following order:

| Condition | Result |
|---|---|
| Machine is non-operational | OUT_OF_SERVICE |
| Machine has no active session | AVAILABLE |
| Current time precedes expectedEndAt | IN_USE |
| Current time equals or exceeds expectedEndAt | DONE |

```mermaid
flowchart TD
    A[Resolve machine status] --> B{Operational?}
    B -->|No| C[OUT_OF_SERVICE]
    B -->|Yes| D{Active session exists?}
    D -->|No| E[AVAILABLE]
    D -->|Yes| F{Expected completion reached?}
    F -->|No| G[IN_USE]
    F -->|Yes| H[DONE]
```

Machine status is not persisted as an independent field.

This avoids redundant representations of machine usage and eliminates the need for a background scheduler solely to update machine status when estimated cycle completion times are reached.

## 8. Laundry Session Lifecycle

A laundry session represents the reported occupancy of a machine rather than only its running cycle.

A session is active if and only if its closure timestamp is null.

### 8.1 Derived Session State

| closedAt | closureReason | Derived State |
|---|---|---|
| null | null | ACTIVE |
| Timestamp | EMPTIED | COMPLETED |
| Timestamp | CANCELLED | CANCELLED |

All other combinations are invalid.

A separate session status field is not persisted.

### 8.2 Session Closure

A session may close for either of the following reasons:

- The machine is reported empty.
- The session is cancelled.

Estimated cycle completion does not close the session.

Closed sessions are retained for historical purposes and cannot be reopened through normal domain operations.

### 8.3 Session Lifecycle Diagram

```mermaid
stateDiagram-v2
    [*] --> ACTIVE : Session created
    ACTIVE --> ACTIVE : Adjust remaining time
    ACTIVE --> ACTIVE : Estimated cycle completes
    ACTIVE --> COMPLETED : Report empty
    ACTIVE --> CANCELLED : Cancel session
    ACTIVE --> CANCELLED : Report machine broken
    COMPLETED --> [*]
    CANCELLED --> [*]
```

## 9. Cycle Duration Configuration

Machine type and cycle duration behavior are modeled independently.

| Duration Mode | Default Duration | Initial User Input |
|---|---|---|
| FIXED | Required | Not required |
| MANUAL | Not applicable | Required |
| ESTIMATED | Required | Optional override |

### 9.1 Initial Machine Configurations

| Machine Category | Machine Type | Duration Mode | Duration |
|---|---|---|---|
| Dryer | DRYER | FIXED | 45 minutes |
| Washer with visible timer | WASHER | MANUAL | User-provided |
| Speed Queen washer without visible timer | WASHER | ESTIMATED | Configurable default |

The backend determines the session start timestamp and calculates the expected completion timestamp from the selected or configured cycle duration.

Remaining cycle time is derived rather than continuously persisted.

Changes to a machine's default duration do not modify existing sessions.

All machine types share the same laundry session lifecycle.

## 10. Domain Operations

### 10.1 Start Session

Preconditions:

- Machine is operational.
- Machine has no active session.
- Initial cycle duration satisfies the machine's duration configuration.

Postconditions:

- A new active session exists.
- Session start and expected completion timestamps are established.
- Machine status derives to IN_USE.

Starting a session must not implicitly close a previous session.

### 10.2 Report Empty

Preconditions:

- Machine is operational.
- Machine has an active session matching the intended session identifier.

Postconditions:

- Session is closed.
- Closure reason is EMPTIED.
- Machine status derives to AVAILABLE.

A machine may be reported empty before its estimated cycle completion if the report reflects its physical condition.

### 10.3 Adjust Remaining Time

Preconditions:

- Machine is operational.
- Machine has an active session matching the intended session identifier.
- Updated remaining duration is valid and positive.

Postconditions:

- Expected completion timestamp is updated based on the current time and reported remaining duration.
- Existing session remains active.
- Machine status derives to IN_USE.

No additional session is created.

### 10.4 Report Cycle Finished

Preconditions:

- Machine is operational.
- Machine has an active session matching the intended session identifier.
- Machine status is IN_USE.

Postconditions:

- Expected completion timestamp is adjusted to reflect immediate completion.
- Session remains active.
- Machine status derives to DONE.

This operation supports cycles that finish earlier than estimated.

### 10.5 Cancel Session

Preconditions:

- Machine is operational.
- Machine has an active session matching the intended session identifier.

Postconditions:

- Session is closed.
- Closure reason is CANCELLED.
- Machine status derives to AVAILABLE.

This operation corrects invalid or interrupted sessions when the machine is reported empty and ready for use.

### 10.6 Report Broken

Precondition:

- Machine is operational.

Postconditions:

- Machine is marked non-operational.
- Any active session is closed with closure reason CANCELLED.
- Machine status derives to OUT_OF_SERVICE.

The operational condition update and session cancellation must occur atomically.

### 10.7 Report Operational

Preconditions:

- Machine is currently non-operational.
- User reports that the machine is operational and empty.

Postconditions:

- Machine is marked operational.
- No historical session is reopened.
- Machine status derives to AVAILABLE.

### 10.8 Automatic Cycle Completion

Condition:

- Current time reaches or exceeds an active session's expected completion timestamp.

Result:

- Machine status derives to DONE.
- Session remains active.
- No persisted data modification is necessary.

## 11. Machine State Transitions

| Current State | Event | Resulting State |
|---|---|---|
| AVAILABLE | Start session | IN_USE |
| IN_USE | Estimated completion reached | DONE |
| IN_USE | Report cycle finished | DONE |
| IN_USE | Adjust remaining time | IN_USE |
| DONE | Adjust remaining time | IN_USE |
| IN_USE | Report empty | AVAILABLE |
| DONE | Report empty | AVAILABLE |
| IN_USE | Cancel session | AVAILABLE |
| DONE | Cancel session | AVAILABLE |
| AVAILABLE | Report broken | OUT_OF_SERVICE |
| IN_USE | Report broken | OUT_OF_SERVICE |
| DONE | Report broken | OUT_OF_SERVICE |
| OUT_OF_SERVICE | Report operational and empty | AVAILABLE |

All unlisted state transitions are prohibited through normal domain operations.

```mermaid
stateDiagram-v2
    AVAILABLE --> IN_USE : Start session
    IN_USE --> DONE : Timer expires or report finished
    IN_USE --> IN_USE : Adjust remaining time
    DONE --> IN_USE : Adjust remaining time
    IN_USE --> AVAILABLE : Report empty or cancel
    DONE --> AVAILABLE : Report empty or cancel
    AVAILABLE --> OUT_OF_SERVICE : Report broken
    IN_USE --> OUT_OF_SERVICE : Report broken
    DONE --> OUT_OF_SERVICE : Report broken
    OUT_OF_SERVICE --> AVAILABLE : Report operational and empty
```

## 12. Business Invariants

### 12.1 Entity Relationships

| ID | Invariant |
|---|---|
| INV-001 | Every machine belongs to exactly one laundry room. |
| INV-002 | Every session belongs to exactly one machine. |
| INV-003 | A machine has at most one active session. |

### 12.2 Machine State

| ID | Invariant |
|---|---|
| INV-004 | A non-operational machine cannot have an active session. |
| INV-005 | A machine is available if and only if it is operational and has no active session. |
| INV-006 | Only available machines may accept new sessions. |
| INV-007 | Every machine must have a valid cycle duration configuration. |
| INV-008 | Restoring a machine must not reopen a historical session. |

### 12.3 Session Lifecycle

| ID | Invariant |
|---|---|
| INV-009 | Newly created sessions are active. |
| INV-010 | A session is active if and only if closedAt is null. |
| INV-011 | closedAt and closureReason must either both be null or both be non-null. |
| INV-012 | A session's initial expected completion timestamp must follow its start timestamp. |
| INV-013 | An adjusted expected completion timestamp cannot precede the session start timestamp. |
| INV-014 | A closure timestamp cannot precede the session start timestamp. |
| INV-015 | Estimated cycle completion does not close a session. |
| INV-016 | Closed sessions cannot be reopened. |
| INV-017 | Starting a new session must not implicitly close an existing session. |
| INV-018 | Closing a session must preserve its historical record. |
| INV-019 | Correcting a session must not create a duplicate active session. |

### 12.4 Community Reporting and Consistency

| ID | Invariant |
|---|---|
| INV-020 | Session ownership is not required to report changes. |
| INV-021 | Session-specific mutations must target the intended active session. |
| INV-022 | Reporting a machine as broken and cancelling its active session must be atomic. |
| INV-023 | Invalid operations must not leave persisted domain state inconsistent. |
| INV-024 | Concurrent operations must preserve all domain invariants. |

## 13. Domain Responsibilities

| Component | Responsibility |
|---|---|
| LaundryRoom | Facility identity and location. |
| Machine | Machine configuration, duration resolution, and operational condition. |
| LaundrySession | Session lifecycle, timestamp validation, time corrections, and closure. |
| MachineStatusResolver | Derive machine status from operational condition, active session, and current time. |
| Application services | Coordinate domain operations, repositories, and transactions. |
| Repositories | Retrieve and persist domain entities. |
| Database | Enforce critical persisted data integrity constraints. |

Entities should expose meaningful domain operations rather than unrestricted public setters for lifecycle-related fields.

Time-dependent domain behavior should receive the current time as an input to support deterministic testing.

The exact class organization and implementation signatures will be established during backend architecture and implementation.

## 14. Concurrency Strategy

### 14.1 Concurrency Requirements

Concurrent operations must not:

- Create multiple active sessions for a machine.
- Create active sessions on non-operational machines.
- Modify closed sessions.
- Close unintended sessions using stale client information.
- Leave machine operational condition and session state inconsistent.

### 14.2 Pessimistic Locking

Machine-level pessimistic database locking will coordinate mutation operations.

Before performing a mutation, the application service will acquire a write lock on the relevant machine record within a database transaction.

All mutation operations must follow the same locking protocol.

Locking is performed at the machine level so that operations on different machines can proceed concurrently.

Transactions will remain short-lived and must not wait for user input or external network operations.

### 14.3 Transaction Boundaries

Application services will establish transaction boundaries.

A mutation follows this general sequence:

1. Begin a transaction.
2. Acquire a pessimistic write lock on the machine.
3. Retrieve the current active session, if one exists.
4. Validate operation preconditions.
5. Execute domain behavior.
6. Persist changes.
7. Commit the transaction.
8. Return updated machine information.

Invalid operations are rejected without committing inconsistent state.

### 14.4 Database Constraints

Critical invariants will also be enforced by database constraints where possible.

A PostgreSQL partial unique index will enforce the restriction that a machine may have at most one active session.

The index will apply to machine identifiers for session records whose closure timestamp is null.

Additional foreign key, nullability, and check constraints will be defined during database design.

### 14.5 Stale Session Requests

Session-specific mutation requests must identify the session they intend to modify.

If the intended session does not match the machine's current active session, the operation must be rejected.

The frontend should retrieve updated machine information after a stale request is rejected.

Session identifier validation prevents requests intended for an older session from accidentally modifying a newer session.

Further protection against stale edits to the same session may be considered during API design.

### 14.6 Excluded Concurrency Mechanisms

The MVP will not require:

- Distributed locks.
- Custom Java synchronization as the primary concurrency mechanism.
- Distributed transaction coordination.
- External concurrency management infrastructure.

## 15. Testing Considerations

Domain unit tests should verify:

- Machine status derivation.
- Cycle duration validation.
- Session creation.
- Session closure and cancellation.
- Remaining-time corrections.
- Early cycle completion.
- Invalid state transitions.
- Session timestamp invariants.
- Broken machine reporting and restoration.

Integration tests should verify:

- Persistence of machine and session information.
- Database integrity constraints.
- Concurrent session creation.
- Concurrent machine reporting operations.
- Atomic broken-machine reporting and session cancellation.
- Transaction rollback behavior.
- Rejection of stale session-specific requests.

## 16. Open Design Questions

The following details will be addressed during architecture, database, API design, or implementation:

- Default estimated Speed Queen cycle duration.
- Minimum and maximum accepted cycle durations.
- Machine numbering and uniqueness conventions.
- Identifier data types.
- Timestamp representation and precision.
- Initial laundry room and machine configuration.
- Domain exception and error response conventions.
- Handling concurrent or stale corrections to the same session.
- Handling stale maintenance reports.
- Detailed persistence mapping.
- API contracts and request validation.
- Historical treatment of cancelled and partially completed sessions.

## 17. Deferred Functionality

The domain model does not currently include:

- User accounts and authentication.
- Session ownership.
- Machine reservations.
- Notification subscriptions.
- Physical machine layout coordinates.
- UNKNOWN machine status.
- Five-minute completion buffers.
- Detailed Speed Queen cycle-setting configurations.
- Automatic machine detection.
- Usage analytics implementation.

These features may be introduced incrementally as justified by future requirements.