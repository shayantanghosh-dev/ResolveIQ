# ResolveIQ

**IT Service Desk & SLA Management System**

ResolveIQ centralizes internal IT support requests, technician assignment, service-level agreement (SLA) tracking and operational analytics in a role-based web application. It replaces fragmented request tracking with an auditable ticket lifecycle.

![Java](https://img.shields.io/badge/Java-21-orange) ![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.2.0-green) ![MySQL](https://img.shields.io/badge/MySQL-8%2B-blue) ![Tests](https://img.shields.io/badge/recorded%20tests-51%20passed-brightgreen)

## Features

| Capability | Administrator | Technician | Employee |
|---|---|---|---|
| Ticket visibility | All tickets | Assigned tickets | Own requests |
| Create requests | Yes | No | Yes |
| Assign open tickets | Yes | No | No |
| Start and resolve work | Yes | Yes | No |
| Close resolved tickets | Yes | No | Yes |
| Analytics | Organization-wide | Personal | Personal |
| Manage accounts | Yes | No | No |
| Password change and logout | Yes | Yes | Yes |

- Priority-based SLA deadlines, overdue tracking and compliance analytics.
- Ticket search, filtering, status history and actor attribution.
- Session authentication, BCrypt password hashing, CSRF protection and ownership checks.
- Optional employee self-registration and local demonstration accounts.
- Responsive HTML/CSS interface with locally bundled Chart.js visualizations.

## Architecture

```mermaid
flowchart LR
    U[Admin / Technician / Employee] --> B[Browser: HTML, CSS, JavaScript]
    B -->|HTTP / JSON + session + CSRF| S[Spring Security filter chain]
    S --> C[REST controllers]
    C --> T[Ticket, Dashboard and Master Data services]
    T --> R[JDBC repositories]
    C --> A[Account controller]
    A --> J[JdbcTemplate]
    R --> J
    J --> H[HikariCP connection pool]
    H --> D[(MySQL)]
```

The frontend and API are served by the same Spring Boot application. Controllers handle HTTP requests, services enforce ticket business rules and repositories execute SQL. Account management uses JdbcTemplate directly. Ticket mutations and history recording use transactions.

### Ticket lifecycle

```mermaid
stateDiagram-v2
    [*] --> OPEN: Employee or admin creates
    OPEN --> ASSIGNED: Admin assigns
    ASSIGNED --> IN_PROGRESS: Technician or admin starts
    IN_PROGRESS --> RESOLVED: Technician or admin resolves
    RESOLVED --> CLOSED: Employee owner or admin closes
    CLOSED --> [*]
```

### Database relationships

```mermaid
erDiagram
    EMPLOYEES ||--o{ TICKETS : submits
    TECHNICIANS o|--o{ TICKETS : assigned_to
    CATEGORIES ||--o{ TICKETS : classifies
    SLA_POLICIES ||--o{ TICKETS : governs
    TICKETS ||--o{ TICKET_HISTORY : records
    EMPLOYEES o|--o| USERS : profile
    TECHNICIANS o|--o| USERS : profile
    USERS o|--o{ TICKET_HISTORY : changes
```

## Technology stack

| Layer | Technology |
|---|---|
| Backend | Java 21 target, Spring Boot 4.2.0, Spring MVC |
| Security | Spring Security 7.2.0, BCrypt, HTTP sessions |
| Persistence | Spring JDBC, JdbcTemplate, HikariCP, MySQL |
| Frontend | HTML5, CSS, vanilla JavaScript, Chart.js 4.4.9 |
| Build and tests | Maven Wrapper, JUnit, Spring Boot integration tests |

## Getting started

### Prerequisites

- JDK 21 or newer, MySQL 8+ and a MySQL client (Workbench or CLI).
- Internet access for the first Maven Wrapper build.
- Port 8080 available. The application binds to 127.0.0.1 by default.

### 1. Database setup

For a **fresh, empty database only**, execute these scripts in MySQL Workbench in order:

1. `database/schema.sql`
2. `database/seed.sql`
3. `database/views.sql`
4. `database/upgrade-users.sql`

The upgrade script adds the users table and audit actor column; run it only once. Do not rerun these scripts on an existing initialized database. `analytics.sql` and `verify-demo.sql` are inspection scripts. Back up existing data before migrations.

### 2. Configure and run (Windows PowerShell)

From the repository root:

```powershell
$env:DB_USERNAME = 'root' # local demo only; prefer a dedicated database user
$c = Get-Credential -UserName $env:DB_USERNAME -Message 'MySQL password'
$env:DB_PASSWORD = $c.GetNetworkCredential().Password
Remove-Variable c
$c = Get-Credential -UserName admin -Message 'Choose a unique admin password (12–72 UTF-8 bytes)'
$env:ADMIN_PASSWORD = $c.GetNetworkCredential().Password
Remove-Variable c
.\mvnw.cmd clean verify
java -jar target\resolveiq-0.0.1-SNAPSHOT.jar
```

On Linux/macOS, set the same environment variables securely and use `./mvnw clean verify` and `java -jar target/resolveiq-0.0.1-SNAPSHOT.jar`.

Open <http://localhost:8080>. Sign in as `admin` with the chosen password. Bootstrap creates an admin only if none exists; it does not reset an existing account. Stop the application before clearing bootstrap credentials from the launching shell. Never commit real passwords.

### 3. Optional local demo

Before launching, set `$env:RESOLVEIQ_DEMO_MODE='true'` and optionally `$env:RESOLVEIQ_SIGNUP_ENABLED='true'`. Both default to false.

| Role | Username | Local demo password |
|---|---|---|
| Employee | employee01 / employee02 | Employee@2026 |
| Technician | technician01 / technician02 | Technician@2026 |

Demo users are linked to seeded profiles 1 and 2 if available; existing accounts are not overwritten. Disable/deactivate these accounts before deployment; switching off demo mode does not delete them. Public signup creates employees only. Admin can also provision accounts through account management.

## API overview

| Method | Endpoint | Access |
|---|---|---|
| GET | `/api/me` | Authenticated |
| GET | `/api/csrf` | CSRF token retrieval |
| GET | `/api/tickets`, `/api/tickets/{id}` | Role-scoped |
| GET | `/api/tickets/{id}/history` | Role-scoped |
| POST | `/api/tickets` | Admin / employee |
| PATCH | `/api/tickets/{id}/assign` | Admin |
| PATCH | `/api/tickets/{id}/status` | Role and transition dependent |
| GET | `/api/dashboard/**` | Admin |
| GET / POST | `/api/users` | Admin |
| PATCH | `/api/users/{id}` | Admin |
| POST | `/api/signup` | Optional public employee registration |
| POST | `/api/me/password` | Authenticated |
| POST | `/logout` | Session logout |

Mutating requests require the CSRF token returned by `/api/csrf`.

## Repository layout

```text
resolveiq/
├── database/                  SQL schema, seed, views, migration
├── docs/                      Security review and dependency inventory
├── src/main/java/com/resolveiq/
│   ├── controller/            REST endpoints
│   ├── service/               Business logic
│   ├── repository/            JDBC persistence
│   ├── security/              Authentication and authorization
│   ├── dto/, model/, enums/    Data contracts and domain types
│   └── exception/             Error handling
├── src/main/resources/static/  Login, signup, account and dashboard UI
├── src/test/                   Automated tests
├── pom.xml
└── mvnw / mvnw.cmd
```

## Testing

Run `./mvnw clean verify` (Windows: `.\mvnw.cmd clean verify`). Tests use the configured MySQL database; use a disposable local test database, not production data. The supplied build reports record 51 passed tests (20 controller, 17 service, 9 repository, 4 ownership, 1 context), with zero failures, errors or skips. These are historical results, not a new CI run. See [security review](docs/security-review.md) for remaining verification gaps.

## Security and deployment status

This is a local portfolio application, not a production security certification. Before exposing it publicly, use HTTPS and secure cookies, disable demo accounts and public signup unless required, use least-privilege database credentials, add login throttling, and complete the live dependency and authorization checks described in [the security review](docs/security-review.md). Report security issues privately rather than posting credentials or sensitive data in issues.

## Roadmap

- AI-assisted technician assignment (not implemented).
- Expanded role-specific HTTP security tests and deployment hardening.
- Automated dependency advisory checks.

No project-wide license has been selected; the bundled Chart.js license is retained.

## Application Screenshots

### Login
![Login](docs/screenshots/login.png)

### Employee Registration
![Signup](docs/screenshots/signup.png)

### Administrator Dashboard
![Admin](docs/screenshots/admin-dashboard.png)

### Technician Dashboard
![Technician](docs/screenshots/technician-dashboard.png)

### Employee Dashboard
![Employee](docs/screenshots/employee-dashboard.png)

### Ticket Management
![Tickets](docs/screenshots/ticket-management.png)

### User Management
![Users](docs/screenshots/user-management.png)
## Hosted portfolio demonstration

The Dockerfile packages the original Spring Boot application for a no-cost, single-instance
Render deployment. It uses the separate `hosted-demo` profile, an isolated H2 database in MySQL
compatibility mode loaded with the existing synthetic seed records. The original MySQL profile
and scripts are unchanged. Admin access requires a unique `ADMIN_PASSWORD` configured in the
hosting dashboard (12–72 UTF-8 bytes; use a strong randomly generated value). Sign in as
`admin`. Demo-password accounts and self-registration are disabled. HTTPS session cookies are
secure in the hosted profile. An unauthenticated `/healthz` endpoint exposes only readiness.

**This is a disposable portfolio demonstration:** tickets and account changes are lost on
restart/redeploy. Do not use it with real IT support or employee records. For durable production
use, retain MySQL with a separately provisioned and secured database, use a migration process,
verify access control, rate limiting and dependency advisories, and implement backup/recovery.


## Recruiter-friendly hosted demo

[Open ResolveIQ](https://resolveiq-wyg5.onrender.com/login.html). Select **Try employee workspace** to create a unique synthetic employee account, inspect its sample ticket and submit your own test requests. The demo never shares admin credentials, and employee API authorization restricts ticket access to the employee's own records. Guest workspaces are capped at 40 per instance and ten tickets each; no real workplace details should be entered. The private administrator signs in with the Render `ADMIN_PASSWORD` and can review operations and technician workflows. The free hosted H2 database is disposable. Production/local MySQL mode and its controlled registration policy are unchanged. Enable the public demo only against an isolated synthetic hosted database.
