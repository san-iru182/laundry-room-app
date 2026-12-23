# Laundry Room App — Software Requirements

## 1. Introduction

### 1.1 Problem Statement

Students using shared laundry facilities often need to physically visit the laundry room to determine whether washers or dryers are available. This can result in unnecessary trips, waiting, and difficulty planning laundry around other activities.

### 1.2 Product Objective

The Laundry Room App aims to improve the shared laundry experience by providing students with a convenient way to view reported machine availability, estimated cycle completion times, and machine operational conditions.

The initial version will rely on community-maintained machine reporting, with the potential to support automated machine tracking in future releases.

### 1.3 Target Users

The primary users are university students who use shared laundry facilities.

Potential future stakeholders include residential college staff, maintenance personnel, and laundry facility administrators.

## 2. MVP Scope

The MVP will provide:

- A visual dashboard displaying washers and dryers.
- Color-coded and labeled machine statuses.
- Manual laundry session reporting.
- Machine-specific cycle duration configuration.
- Estimated remaining cycle time.
- Automatic reflection of estimated cycle completion.
- Manual reporting of clothes removal.
- Community-maintained machine status corrections.
- Broken machine reporting.
- Periodic machine status synchronization.
- Persistent laundry session history.

The initial application will focus on a single laundry room.

### 2.1 Out of Scope

The following features are deferred to future releases:

- User accounts and authentication.
- Personalized notifications.
- Machine availability notifications.
- Historical usage analytics.
- Multiple laundry room selection.
- Physical laundry room floor plans.
- WebSocket or Server-Sent Event communication.
- Detailed Speed Queen cycle-setting configurations.
- Automatic machine detection.
- IoT sensors and smart machine API integration.
- Machine reservations.

## 3. Functional Requirements

### 3.1 Laundry Room Dashboard

| ID     | Requirement                                                                      |
|--------|----------------------------------------------------------------------------------|
| FR-001 | The system shall display the machines belonging to the laundry room.             |
| FR-002 | The system shall group machines by washer and dryer type.                        |
| FR-003 | The system shall display each machine's identifying number.                      |
| FR-004 | The system shall display each machine's current reported status.                 |
| FR-005 | The system shall visually distinguish machine statuses using colors and text.    |
| FR-006 | The system shall display the estimated remaining cycle time for machines in use. |

### 3.2 Laundry Session Management

| ID     | Requirement                                                                           |
|--------|---------------------------------------------------------------------------------------|
| FR-007 | The system shall allow users to manually report the start of a laundry session.       |
| FR-008 | The system shall determine the expected completion time of a laundry session.         |
| FR-009 | The system shall reflect estimated cycle completion automatically.                    |
| FR-010 | The system shall allow users to report that a machine has been emptied.               |
| FR-011 | The system shall prevent multiple active sessions from existing for the same machine. |
| FR-012 | The system shall retain historical laundry session records.                           |

### 3.3 Cycle Duration Management

| ID     | Requirement                                                                                            |
|--------|--------------------------------------------------------------------------------------------------------|
| FR-013 | The system shall support different methods of determining machine cycle duration.                      |
| FR-014 | The system shall use a fixed 45-minute duration for the initial dryer's normal cycle.                  |
| FR-015 | The system shall allow users to enter the displayed cycle duration for washers with visible timers.    |
| FR-016 | The system shall provide a configurable default estimated duration for washers without visible timers. |
| FR-017 | The system shall allow users to adjust estimated cycle durations before starting a session.            |
| FR-018 | The system shall validate user-provided cycle durations.                                               |

### 3.4 Community Reporting

| ID     | Requirement                                                                                                   |
|--------|---------------------------------------------------------------------------------------------------------------|
| FR-019 | The system shall allow users to report machine usage without requiring an account.                            |
| FR-020 | The system shall allow users to report that a machine has been emptied regardless of who started the session. |
| FR-021 | The system shall allow users to correct inaccurate machine status information.                                |
| FR-022 | The system shall allow users to report an untracked running cycle.                                            |
| FR-023 | The system shall allow users to correct inaccurate remaining cycle durations.                                 |
| FR-024 | The system shall allow users to report a machine as broken.                                                   |
| FR-025 | The system shall allow users to report that a previously broken machine is operational and empty.             |

### 3.5 Data Synchronization

| ID     | Requirement                                                                                        |
|--------|----------------------------------------------------------------------------------------------------|
| FR-026 | The system shall retrieve current machine information when the application is opened.              |
| FR-027 | The application shall periodically refresh machine information without requiring user interaction. |
| FR-028 | The application shall refresh relevant machine information after a successful user action.         |
| FR-029 | The application shall allow users to manually refresh machine information.                         |

## 4. Machine States

The system supports four machine statuses.

| Status         | Description                                                                                       |
|----------------|---------------------------------------------------------------------------------------------------|
| AVAILABLE      | The machine is reported empty and ready for use.                                                  |
| IN_USE         | The machine has a reported running cycle that has not reached its estimated completion time.      |
| DONE           | The estimated cycle completion time has been reached, but clothes have not been reported removed. |
| OUT_OF_SERVICE | The machine has been reported broken or otherwise unusable.                                       |

Machine status represents the application's best-known information rather than independently verified physical machine conditions.

### 4.1 Normal State Transitions

| Current State | Event                             | Resulting State |
|---------------|-----------------------------------|-----------------|
| AVAILABLE     | Laundry session started           | IN_USE          |
| IN_USE        | Estimated completion time reached | DONE            |
| DONE          | Machine reported empty            | AVAILABLE       |

### 4.2 Status Correction and Maintenance

The system shall support community-maintained corrections when reported machine information does not reflect its physical condition.

Users may report machines as broken or report previously broken machines as operational and empty.

Out-of-service machines shall not accept new laundry sessions. Reporting a machine as broken shall cancel any existing active session.

Detailed machine state transitions, session closure behavior, operation preconditions, and business invariants are defined in the [Domain Model](domain-model.md).

## 5. Business Rules

| ID     | Business Rule                                                                                               |
|--------|-------------------------------------------------------------------------------------------------------------|
| BR-001 | A machine belongs to exactly one laundry room.                                                              |
| BR-002 | A laundry session belongs to exactly one machine.                                                           |
| BR-003 | A machine may have multiple historical laundry sessions.                                                    |
| BR-004 | A machine may have at most one active laundry session at a time.                                            |
| BR-005 | Only available machines may accept new laundry sessions through the normal start operation.                 |
| BR-006 | The expected completion time is determined from the session start time and selected or configured duration. |
| BR-007 | Estimated cycle completion and laundry session closure represent separate events.                           |
| BR-008 | A completed cycle shall remain DONE until manually reported empty or otherwise corrected.                   |
| BR-009 | Reaching the estimated completion time shall not automatically make a machine available.                    |
| BR-010 | No additional grace period or time buffer shall be applied to cycle completion.                             |
| BR-011 | Users are not required to own a laundry session to report changes to it.                                    |
| BR-012 | Out-of-service machines cannot accept new sessions.                                                         |
| BR-013 | Correcting an existing session's duration shall not create a duplicate session.                             |
| BR-014 | Changes to a machine's default duration shall not modify existing sessions.                                 |
| BR-015 | Invalid operations shall not leave machine and session information inconsistent.                            |
| BR-016 | Historical session records shall be preserved.                                                              |
| BR-017 | Reporting a machine as broken shall cancel any active laundry session.                                      |
| BR-018 | Restoring a machine shall not reopen a previously closed session.                                           |
| BR-019 | Session-specific operations shall only modify the intended active session.                                  |

## 6. Non-Functional Requirements

### 6.1 Reliability and Data Integrity

| ID      | Requirement                                                                            |
|---------|----------------------------------------------------------------------------------------|
| NFR-001 | Concurrent requests shall not create conflicting active sessions for the same machine. |
| NFR-002 | Machine and session data shall survive application restarts.                           |
| NFR-003 | Invalid requests shall not corrupt application data.                                   |

### 6.2 Usability and Accessibility

| ID      | Requirement                                                                          |
|---------|--------------------------------------------------------------------------------------|
| NFR-004 | The application shall be usable on mobile and desktop devices.                       |
| NFR-005 | Machine statuses shall be distinguishable without relying exclusively on color.      |
| NFR-006 | Users shall be able to view machine availability without authentication.             |
| NFR-007 | The application shall clearly communicate that cycle completion times are estimates. |

### 6.3 Security

| ID      | Requirement                                                                                 |
|---------|---------------------------------------------------------------------------------------------|
| NFR-008 | Sensitive configuration and database credentials shall not be committed to version control. |
| NFR-009 | User-provided input shall be validated before modifying persistent application data.        |
| NFR-010 | The MVP shall not require the collection of personally identifiable information.            |

### 6.4 Performance

| ID      | Requirement                                                                                                                   |
|---------|-------------------------------------------------------------------------------------------------------------------------------|
| NFR-011 | Machine availability information should refresh within 15 seconds under normal foreground application and network conditions. |
| NFR-012 | The application should remain responsive while periodically retrieving updated machine information.                           |

### 6.5 Maintainability and Extensibility

| ID      | Requirement                                                                                                                                  |
|---------|----------------------------------------------------------------------------------------------------------------------------------------------|
| NFR-013 | Core business logic shall be separated from presentation and persistence concerns.                                                           |
| NFR-014 | The system should accommodate additional machine duration configurations without requiring changes to unrelated session management behavior. |
| NFR-015 | Future automatic machine reporting should be possible without replacing the core laundry session model.                                      |
| NFR-016 | The underlying data model should accommodate multiple laundry rooms.                                                                         |

### 6.6 Testability and Development

| ID      | Requirement                                                                                            |
|---------|--------------------------------------------------------------------------------------------------------|
| NFR-017 | Critical business rules shall be covered by automated tests.                                           |
| NFR-018 | The backend shall be automatically built and tested through continuous integration.                    |
| NFR-019 | Developers shall be able to reproduce the local development environment using documented instructions. |
| NFR-020 | Database schema changes shall be version controlled.                                                   |

## 7. Assumptions

- Students will voluntarily contribute machine status information.
- Community reports may occasionally be inaccurate or outdated.
- Machines are identified by numbers recognizable to students.
- Dryers in the initial deployment have a fixed 45-minute cycle.
- Some washers display their cycle duration digitally.
- Speed Queen washers without visible timers require estimated cycle durations.
- Internet connectivity is available when users interact with the application.
- Initial testing will occur within a trusted community.

## 8. Constraints

- The MVP has no direct connection to physical laundry machines.
- Actual machine operation cannot be independently verified.
- Estimated cycle completion may differ from actual cycle completion.
- The application does not physically start, stop, reserve, or control laundry machines.
- Community-maintained reporting cannot guarantee the accuracy of submitted information.

## 9. Open Questions

The following details remain to be resolved:

- Default estimated duration for Speed Queen washers.
- Minimum and maximum accepted cycle durations.
- Machine numbering and identification conventions.
- Initial machine and laundry room configuration.
- Handling stale data and failed synchronization requests.
- Measurable API latency and load-testing targets.

## 10. Future Development

Future development may introduce:

- User authentication and session ownership.
- Personalized completion notifications.
- Machine availability notifications.
- Historical utilization and peak-hour analytics.
- Multiple laundry room support.
- Physical laundry room layouts.
- Real-time status updates.
- Speed Queen duration estimation based on cycle settings.
- Automatic machine monitoring through hardware or external APIs.

Future functionality should be introduced incrementally based on user needs and observed limitations of the existing application.