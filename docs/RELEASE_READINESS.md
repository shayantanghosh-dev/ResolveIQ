# Release readiness checklist

Audit scope: 30 December 2026. This is an engineering portfolio release with synthetic data and free-tier hosting, not a production certification. The controls below distinguish implemented protections from remaining verification or operational work.

| Control | Evidence and remaining work |
|---|---|
| Authentication | Spring Security HTTP sessions, BCrypt and secure hosted cookies; guest/signup only on explicit synthetic config. |
| Authorization | Role-scoped routes, ownership checks and inactive-account revocation. Cross-role tests and controller checks. |
| Input validation | Ticket and account field constraints, password byte length, prepared JDBC parameters and status transitions. |
| Database transactions | Ticket changes/history and provisioning use Spring transactions. H2 CI does not substitute for MySQL compatibility testing. |
| API rate limiting | New bounded per-client login (20/min) and provisioning (8/min) limits; process-local, not distributed. |
| Error handling | Spring error handlers return generic errors; provisioning throttle returns 429 with Retry-After, login throttle returns to the sign-in page with feedback. |
| Automated testing | Java 21 H2 tests and package run in CI; new limiter regression tests, local Maven unavailable in audit environment. |
| Secret management | ADMIN_PASSWORD is injected through hosting; never use a seeded password in public deployment. |
| Dependency scanning | Weekly OSV dependency scan and Dependabot configuration; verify initial scan and remediate compatible upgrades. |
| Database migrations | Ordered, checksum-verified MySQL migrations with a database-scoped lock. Fresh install and safe replay with a preserved fixture verified in MySQL 8.4; live demo uses H2 and is not a durable production database. |
| Deployment pipeline | GitHub Actions Java 21 CI, Vercel frontend and Render Spring backend. |
| Application monitoring | GET /healthz readiness and provider logs; no externally configured uptime alert or SLO verified. |
| Request logging | New correlation ID, method, category, status and timing logs; no query strings or credentials. |
| Performance testing | H2 hosted smoke and bounded guest quotas; Chromium reports local readiness with a 20-second regression threshold, not sustained load or MySQL query profiling. |
| Accessibility | Labeled controls, semantic tables and corrected audit-history list; automated axe contrast and keyboard-focus checks on tested screens. Manual screen-reader audit outstanding. |
| Mobile responsiveness | Chromium at 320, 390, 768 and 1440 CSS pixels verifies login, employee overview and ticket details, including overflow. |
| Backup and recovery | Hosted H2 is in-memory and disposable. CI rehearses MySQL dump/restore to a separate disposable database, verifying fixture, ledger and ticket view. Private MySQL still requires real backup and restoration planning. |
| Rollback strategy | Record previous Vercel/Render revision; roll back both sides together if incompatible; never roll back SQL blindly. |
| Code review | PR checklist and reviewable changes; independent human review remains outstanding. |
| Security testing | Existing ownership, CRUD and transition tests; new limiter unit tests. CSRF and role boundary regression in CI, no adversarial pentest. |

## Release and rollback checklist

1. Review the diff and dependency advisory results. Run the repository CI and all applicable isolated tests; do not deploy a failed build.
2. Record the currently working deployment revision(s), configuration names (never values), and health endpoint. For persistent data, take a backup before any migration and prove a restore on a separate disposable database.
3. Deploy the reviewed revision; smoke test anonymous access, sign-in, ownership boundaries, invalid inputs and mobile navigation with synthetic data only. Never stress-test a free public deployment.
4. Check provider logs, error frequency and response latency. On regression, restore the previous compatible deployment, verify health and test the critical journey again. Data/schema rollback must be separately planned and validated.
5. Track outstanding controls as release blockers for real production use; do not claim independent review, zero vulnerabilities, availability SLOs or tested disaster recovery without evidence.


## Browser and migration regression checks

Chromium verifies sign-in, employee overview and ticket audit history at 320, 390, 768 and 1440 CSS pixels. Checks cover document overflow, keyboard focus, WCAG A/AA rules (including contrast, list semantics and scrollable-region focus), and a 20-second local interaction budget. The isolated browser context permits the axe injection while asserting the application's CSP; the deployed CSP is unchanged. MySQL 8.4 CI exercises a fresh migration, repeated migration and preservation of a synthetic row. MySQL DDL is not transactional; use the migration ledger, database backup and forward repair if a DDL migration is interrupted.

- [Browser verification](https://github.com/shayantanghosh-dev/ResolveIQ/actions/workflows/browser-verification.yml)
- [Database verification](https://github.com/shayantanghosh-dev/ResolveIQ/actions/workflows/database-verification.yml)

These are regression checks, not a full accessibility certification, a production capacity test, or a guarantee of recovery of live data.
