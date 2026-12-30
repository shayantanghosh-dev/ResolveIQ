<h1 align="center">ResolveIQ</h1>
<p align="center"><b>IT service desk · Role-based ticket workflows · SLA analytics</b><br/>Submit and triage support requests, manage priority-based SLA deadlines and inspect an auditable ticket history.</p>
<p align="center">
  <a href="https://resolveiq-sand.vercel.app/"><img src="https://img.shields.io/badge/Live_Demo-4F46E5?style=flat-square&logo=vercel&logoColor=white" alt="Live demo"/></a>
  <a href="https://github.com/shayantanghosh-dev/ResolveIQ/actions/workflows/ci.yml"><img src="https://github.com/shayantanghosh-dev/ResolveIQ/actions/workflows/ci.yml/badge.svg?branch=main" alt="CI"/></a>
  <a href="https://docs.oracle.com/en/java/javase/21/"><img src="https://img.shields.io/badge/Java_21-ED8B00?style=flat-square&logo=openjdk&logoColor=white" alt="Java 21"/></a>
  <a href="https://spring.io/projects/spring-boot"><img src="https://img.shields.io/badge/Spring_Boot-6DB33F?style=flat-square&logo=springboot&logoColor=white" alt="Spring Boot"/></a>
  <a href="https://spring.io/projects/spring-security"><img src="https://img.shields.io/badge/Spring_Security-6DB33F?style=flat-square&logo=springsecurity&logoColor=white" alt="Spring Security"/></a>
  <a href="https://docs.oracle.com/javase/tutorial/jdbc/"><img src="https://img.shields.io/badge/JDBC-475569?style=flat-square&logoColor=white" alt="JDBC"/></a>
  <a href="https://dev.mysql.com/doc/"><img src="https://img.shields.io/badge/MySQL-4479A1?style=flat-square&logo=mysql&logoColor=white" alt="MySQL"/></a>
</p>

[![ResolveIQ's live employee workspace and ticket KPIs](docs/screenshots/employee-dashboard.jpg)](docs/screenshots/employee-dashboard.jpg)

## Overview

ResolveIQ centralizes IT support requests into a structured, auditable workflow. Employees submit incidents, technicians work assigned tickets, and administrators manage assignment, service commitments and operational performance. Instead of tracking issues across email and spreadsheets, the application models ownership, state transitions and time-bound service agreements in a relational database.

**[Open the live demo](https://resolveiq-sand.vercel.app/)** · [Screenshots](#live-screenshots) · [Architecture](#architecture) · [Local setup](#getting-started) · [API](#api-overview) · [Testing](#testing) · [Deployment](#hosted-portfolio-demonstration) · [Release readiness](docs/RELEASE_READINESS.md)

### Recruiter walkthrough

1. Choose **Create account** to register a disposable employee identity (the sign-in username starts with `demo_`), or **Try employee workspace** for immediate credential-free access with a sample ticket.
2. Review your support-request overview and the seeded network incident. Create a synthetic ticket, select a priority and view its calculated SLA deadline.
3. Open **My tickets**, filter by status, priority, category or SLA status, and open a ticket to inspect its state and history.
4. Open **SLA Policies** to inspect the configured resolution targets. Administrator and technician workflows require authorized local or private accounts; the public visitor is an employee, never an admin.

The Vercel frontend loads separately from the Render Java API. Authentication and tickets still require the free backend to wake; accounts and data reset on sleep/redeploy. Use only synthetic support requests.

### Live screenshots

| Ticket management | SLA policy configuration |
|---|---|
| [![My tickets and filters](docs/screenshots/ticket-management.jpg)](docs/screenshots/ticket-management.jpg) | [![Priority-based SLA targets](docs/screenshots/sla-policies.jpg)](docs/screenshots/sla-policies.jpg) |

Captured from the live portfolio demo on 29 December 2026. The demo uses synthetic records.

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
    H --> D["MySQL (local/private) or H2 (hosted demo)"]
```

Local/private mode serves the frontend and API from one Spring Boot application. The hosted mode uses Vercel static assets and same-origin rewrites to the Render Spring API, backed by in-memory H2. Controllers handle HTTP requests, services enforce ticket business rules and repositories execute SQL. Account management uses JdbcTemplate directly. Ticket mutations and history recording use transactions.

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

### SLA calculation

The seeded system assigns 4 hours to Critical, 8 hours to High, 24 hours to Medium and 48 hours to Low priority. Deadline and status fields are evaluated against the stored policy; resolved tickets retain their outcome and history. Access and transitions are enforced on the server, not just hidden in the UI.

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
| Persistence | Spring JDBC, JdbcTemplate, HikariCP, MySQL (local), H2 (hosted) |
| Frontend | HTML5, CSS, vanilla JavaScript, Chart.js 4.4.9 |
| Build and tests | Maven Wrapper, JUnit, Spring Boot integration tests |

## Getting started

### Prerequisites

- JDK 21 or newer, MySQL 8+ and a MySQL client (Workbench or CLI).
- Internet access for the first Maven Wrapper build.
- Port 8080 available. The application binds to 127.0.0.1 by default.

Clone the repository first:

```bash
git clone https://github.com/shayantanghosh-dev/ResolveIQ.git
cd ResolveIQ
```

### 1. Database setup

For a **fresh, disposable local database**, create an empty `resolveiq` MySQL database and a dedicated migration user. Run the versioned migration runner in Bash (Git Bash or WSL on Windows):

```bash
export MYSQL_DATABASE=resolveiq
export MYSQL_USER=your_migration_user
export MYSQL_HOST=127.0.0.1
# Use a protected MySQL client configuration or session environment for the password.
bash database/migrate.sh
```

The migration ledger records ordered, checksum-verified migrations for tables, account/audit history and views. Optional `database/seed.sql` is for the fresh local `resolveiq` instance only; the runner never applies it. Older schema, views and upgrade scripts are retained as historical reference, not an alternative migration process. For an existing database, back up and review its schema before applying any migration. MySQL DDL auto-commits. `analytics.sql` and `verify-demo.sql` are inspection scripts.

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

The public hosted demo is the recommended recruiter experience. For a disposable private local database, the application also supports local demo accounts through `RESOLVEIQ_DEMO_MODE=true` and optional employee self-registration via `RESOLVEIQ_SIGNUP_ENABLED=true`. Both flags default to false. Never enable known seeded credentials on an internet-accessible deployment. Use the admin account management screen to provision unique credentials for local testing, and deactivate seeded demo users before deployment; disabling the flag does not remove existing accounts.

## API overview

| Method | Endpoint | Access |
|---|---|---|
| GET | `/api/me` | Authenticated |
| GET | `/api/csrf` | CSRF token retrieval |
| GET | `/api/registration` | Public registration availability |
| GET | `/api/tickets`, `/api/tickets/{id}` | Role-scoped |
| GET | `/api/tickets/{id}/history` | Role-scoped |
| POST | `/api/tickets` | Admin / employee |
| PATCH | `/api/tickets/{id}/assign` | Admin |
| PATCH | `/api/tickets/{id}/status` | Role and transition dependent |
| GET | `/api/dashboard/**` | Admin |
| GET / POST | `/api/users` | Admin |
| PATCH | `/api/users/{id}` | Admin |
| POST | `/api/signup` | Optional public employee registration |
| POST | `/api/demo` | Hosted sample employee provisioning |
| POST | `/api/me/password` | Authenticated |
| POST | `/logout` | Session logout |
| GET | `/healthz` | Public readiness |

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

Run `./mvnw clean verify` (Windows: `.\mvnw.cmd clean verify`). The local default profile uses MySQL; always use a disposable test database. CI uses the independent H2 `hosted-demo` profile and archives Surefire reports. To reproduce the H2 test set, configure `SPRING_PROFILES_ACTIVE=hosted-demo` and `RESOLVEIQ_PUBLIC_DEMO=true` and run `./mvnw -Dserver.servlet.session.cookie.secure=false test`. The supplied build reports record 51 passed tests (20 controller, 17 service, 9 repository, 4 ownership, 1 context), with zero failures, errors or skips. These are historical results, not a fresh count. The additional limiter regression tests cover independent clients, reset and bounded memory. [CI runs](https://github.com/shayantanghosh-dev/ResolveIQ/actions/workflows/ci.yml) · See the [20-control release readiness checklist](docs/RELEASE_READINESS.md) for security, testing, observability, operational limits and recovery procedures. See [security review](docs/security-review.md) for remaining verification gaps.

## Security and deployment status

The isolated hosted demo is live; the full MySQL mode is designed for local/private use. This is not a production security certification. Before exposing a durable deployment publicly, use HTTPS and secure cookies, disable demo accounts and public signup unless required, use least-privilege database credentials, use distributed login throttling, and complete the live dependency and authorization checks described in [the security review](docs/security-review.md). Report security issues privately rather than posting credentials or sensitive data in issues.

## Roadmap

- AI-assisted technician assignment (not implemented).
- Expanded role-specific HTTP security tests and deployment hardening.
- Review results of the weekly OSV dependency scan and compatible Dependabot updates.

No project-wide license has been selected; the bundled Chart.js license is retained.

## Hosted portfolio demonstration

The Dockerfile packages the original Spring Boot application for a no-cost, single-instance
Render deployment. Vercel serves the static interface from `src/main/resources/static/` with same-origin API, login and logout rewrites configured in [vercel.json](src/main/resources/static/vercel.json). The [Render entry point](https://resolveiq-wyg5.onrender.com/login.html) remains a fallback. The backend uses the separate `hosted-demo` profile, an isolated H2 database in MySQL
compatibility mode loaded with the existing synthetic seed records. The original MySQL profile
and scripts are unchanged. Admin access requires a unique `ADMIN_PASSWORD` configured in the
hosting dashboard (12–72 UTF-8 bytes; use a strong randomly generated value). Sign in as
`admin`. Shared demo-password accounts and unrestricted registration are disabled. Public demo mode allows bounded synthetic employee registration only, with no real personal information. HTTPS session cookies are
secure in the hosted profile. An unauthenticated `/healthz` endpoint exposes readiness. A bounded process-local guard limits login and employee provisioning attempts and adds request IDs, status and timing logs without credentials or query strings.

**This is a disposable portfolio demonstration:** tickets and account changes are lost on
restart/redeploy. Do not use it with real IT support or employee records. For durable production
use, retain MySQL with a separately provisioned and secured database, use the versioned migration process with a reviewed rollout,
verify access control, rate limiting and dependency advisories, and implement backup/recovery.


### Public demo boundaries

The **Try employee workspace** flow creates a unique synthetic employee account, permits sample ticket inspection and allows synthetic test requests. The demo never shares admin credentials, and employee API authorization restricts ticket access to the employee's own records. Guest workspaces are capped at 40 per instance and ten tickets each; no real workplace details should be entered. The private administrator signs in with the Render `ADMIN_PASSWORD` and can review operations and technician workflows. The free hosted H2 database is disposable. Production/local MySQL mode and its controlled registration policy are unchanged. Enable the public demo only against an isolated synthetic hosted database.


### Live end-to-end verification

The [live E2E workflow](https://github.com/shayantanghosh-dev/ResolveIQ/actions/workflows/live-e2e.yml) checks employee registration/sign-in, ticket creation, audit history, account settings, logout and layouts at 1440, 768, 390 and 320 px. [Previous live registration](https://github.com/shayantanghosh-dev/ResolveIQ/actions/runs/52750373151) confirmed the account paths and initial layouts; its ticket lookup used the wrong table selector. The [post-deployment live rerun](https://github.com/shayantanghosh-dev/ResolveIQ/actions/runs/52795557765/attempts/2) passed all 39 checks with zero failures or uncaught browser exceptions, including the employee ticket, audit history, account settings, mobile drawer dismissal/focus restoration, dialog close and signed-out redirect. The keyboard handler is scoped to the workspace and covered by isolated browser regression tests. Registration is opt-in on manual runs; privileged workflows remain isolated in CI.

---

<p align="center"><sub>Built by <a href="https://github.com/shayantanghosh-dev">Shayantan Ghosh</a> · Java backend engineering and relational service workflows</sub></p>


## Release verification

[Browser verification](https://github.com/shayantanghosh-dev/ResolveIQ/actions/workflows/browser-verification.yml) | [Database verification](https://github.com/shayantanghosh-dev/ResolveIQ/actions/workflows/database-verification.yml) | [Release readiness and limitations](docs/RELEASE_READINESS.md)

Chromium verifies sign-in, employee overview and ticket audit history at 320, 390, 768 and 1440 CSS pixels. Checks cover document overflow, keyboard focus, WCAG A/AA rules (including contrast, list semantics and scrollable-region focus), and a 20-second local interaction budget. The isolated browser context permits the axe injection while asserting the application's CSP; the deployed CSP is unchanged. MySQL 8.4 CI exercises a fresh migration, repeated migration and preservation of a synthetic row. MySQL DDL is not transactional; use the migration ledger, database backup and forward repair if a DDL migration is interrupted.


The MySQL CI workflow also rehearses restoring a synthetic database into a separate schema and checks its migration ledger, fixture and ticket view.
