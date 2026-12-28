# Laundry Room App

A web application designed to help students quickly check washer and dryer availability in shared laundry facilities.

The application aims to make laundry room usage more convenient by displaying reported machine availability, estimated cycle completion times, and machine operational conditions.

The initial version relies on community-maintained reporting, with the long-term goal of supporting automated machine monitoring, notifications, and usage analytics.

## Project Status

**Currently in the planning and design phase.**

Completed:

- Backend development environment setup
- PostgreSQL infrastructure using Docker Compose
- Database migration configuration using Flyway
- Backend continuous integration using GitHub Actions

Current work:

- Defining MVP requirements
- Modeling the application domain and machine lifecycle
- Designing the system architecture
- Designing the database schema and REST API

## MVP Features

### Laundry Room Dashboard

- Display washers and dryers in a grid grouped by machine type.
- Display color-coded and labeled machine statuses.
- Show estimated remaining cycle times.
- Automatically refresh machine information through periodic polling.

### Laundry Session Management

- Manually report the start of a laundry session.
- Determine cycle duration based on machine configuration.
- Automatically reflect estimated cycle completion.
- Manually report when clothes have been removed.
- Prevent conflicting active sessions on the same machine.
- Retain historical laundry session records.

### Community Reporting

- Allow students to report machine usage without requiring an account.
- Allow users to correct inaccurate machine status information.
- Report broken or unavailable machines.
- Report when previously broken machines are operational again.

## Machine Statuses

| Status | Description |
|---|---|
| `AVAILABLE` | Machine is reported empty and ready to use. |
| `IN_USE` | Machine has a reported running cycle. |
| `DONE` | Estimated cycle completion time has been reached, but clothes have not been reported removed. |
| `OUT_OF_SERVICE` | Machine has been reported broken or otherwise unusable. |

Machine availability is based on community reports and estimated cycle durations rather than direct communication with physical laundry machines.

## Future Features

- User accounts and authentication
- Laundry cycle completion notifications
- Machine availability notifications
- Historical usage analytics and peak-hour recommendations
- Multiple laundry room support
- Visual representations of physical laundry room layouts
- Real-time status updates using WebSockets or Server-Sent Events
- Speed Queen cycle duration estimation based on machine settings
- Automatic machine monitoring through sensors or smart machine APIs

## Tech Stack

| Component | Technology |
|---|---|
| Backend | Java 21, Spring Boot |
| Database | PostgreSQL 17 |
| Persistence | Spring Data JPA, Hibernate |
| Database Migrations | Flyway |
| Frontend | TBD |
| API | REST |
| Build Tool | Maven |
| Local Infrastructure | Docker, Docker Compose |
| Continuous Integration | GitHub Actions |
| Version Control | Git, GitHub |

Additional technologies may be introduced as the project develops.

## Repository Structure

```text
laundry-room-app/
├── .github/
│   └── workflows/       # Continuous integration workflows
├── backend/             # Spring Boot backend
├── frontend/            # Web application frontend
├── docs/                # Requirements and technical documentation
├── .env.example         # Example environment configuration
├── compose.yaml         # Local infrastructure configuration
└── README.md
```

## Documentation

| Document                                      | Description                                                                                                                                                          |
|-----------------------------------------------|----------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| [Software Requirements](docs/requirements.md) | MVP scope, functional requirements, non-functional requirements, and business rules.                                                                                 |
| [Domain Model](docs/domain-model.md)          | Core domain entities, relationships, lifecycle behavior, state transitions, business invariants, and concurrency strategy.                                           |
| [Backend Architecture](docs/architecture.md)  | Architectural styles, feature boundaries, component responsibilities, dependency rules, persistence strategies, concurrency, observability, and testing conventions. |
| [Architecture Decision Records](docs/adr/README.md) | Significant architectural decisions, alternatives considered, trade-offs, and decision history. |

Additional documentation will be introduced as the project develops, including:

- System architecture
- Database design
- REST API design
- Architecture Decision Records (ADRs)

## Local Development Setup

### Prerequisites

- Java 21
- Docker Desktop
- Docker Compose
- Git

Maven is provided through the Maven Wrapper and does not require a separate installation.

### 1. Environment Configuration

From the root of the repository, copy the example environment configuration:

```powershell
Copy-Item .env.example .env
```

Update the values in `.env` as necessary. This file contains local database credentials and should not be committed to version control.

### 2. Start the Database

Ensure Docker Desktop is running, then execute:

```powershell
docker compose up -d
docker compose ps
```

PostgreSQL runs inside a Docker container with persistent volume storage.

The default host port is `5433`, while PostgreSQL uses port `5432` inside the container.

### 3. Load Environment Variables

From the repository root, run:

```powershell
Get-Content .env | ForEach-Object {
    if ($_ -match '^([^#=]+)=(.*)$') {
        [Environment]::SetEnvironmentVariable(
            $matches[1].Trim(),
            $matches[2],
            "Process"
        )
    }
}
```

Environment variables are loaded into the current PowerShell session.

### 4. Run the Backend

Using the same PowerShell session:

```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

The backend runs at [http://localhost:8080](http://localhost:8080) by default.

Flyway manages database schema migrations during application startup.

### 5. Run Tests

Ensure PostgreSQL is running and environment variables are loaded.

From the `backend/` directory, execute:

```powershell
.\mvnw.cmd clean test
```

To execute the full Maven verification lifecycle:

```powershell
.\mvnw.cmd clean verify
```

### 6. Stop the Database

From the repository root:

```powershell
docker compose down
```

Database data is preserved in a Docker volume.

**Warning:** Running `docker compose down -v` removes the volume and deletes the local database data.

## Continuous Integration

The backend uses GitHub Actions to automatically build and test the application on branch pushes and pull requests targeting `main`.

The CI workflow:

- Configures a Java 21 development environment.
- Caches Maven dependencies.
- Starts an isolated PostgreSQL service container.
- Builds and verifies the backend using the Maven Wrapper.

The CI database is independent of each developer's local database environment.

Workflow configuration: [backend-ci.yaml](.github/workflows/backend-ci.yaml)

## Development Roadmap

| Phase | Objective | Status |
|---|---|---|
| 0 | Development infrastructure and CI | Completed |
| 1 | Requirements and system design | In progress |
| 2 | Core backend implementation | Planned |
| 3 | Frontend dashboard and user interactions | Planned |
| 4 | Full-stack integration and testing | Planned |
| 5 | MVP deployment | Planned |
| 6 | Notifications, analytics, and additional features | Future |
| 7 | Automatic machine monitoring | Future |

## Contributing

Development follows an issue-driven workflow:

1. Create a GitHub issue describing the task and acceptance criteria.
2. Create a dedicated branch from `main`.
3. Implement and test the changes.
4. Open a pull request linked to the corresponding issue.
5. Review the changes and verify that CI checks pass.
6. Merge the pull request into `main`.

Changes should remain focused on a single logical purpose. Relevant tests and documentation should be updated alongside implementation changes.

## Project Goal

The long-term goal is to develop a reliable and extensible laundry room availability platform that begins with simple community-maintained reporting and evolves toward automated machine monitoring.

Development emphasizes incremental delivery, maintainability, automated testing, and practical software engineering practices.