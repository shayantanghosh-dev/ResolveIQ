# Security and dependency review

Scope: supplied resolveiq.zip, source, bundled JAR and historical Surefire reports. Static review only; no live penetration test. Application Java/JS behavior was not changed. Three duplicate CREATE INDEX declarations were removed from the fresh-install schema to avoid duplicate-key-name errors; SQL execution has not been re-tested.

## Results

- Six first-party JavaScript files passed `node --check`.
- Packaged resources match source resources byte-for-byte.
- Historical Surefire reports: 51 tests, zero failures/errors/skips. Fresh Maven execution blocked: wrapper distribution could not be downloaded.
- Targeted plaintext secret pattern search found no matching private key, GitHub classic token, AWS access key or quoted DB/admin environment assignment in searched working files. This is not a comprehensive secret scanner; known demo/test passwords are present intentionally. Git metadata and generated reports are excluded from release.
- Runtime inventory extracted from nested JARs plus vendored Chart.js: 52 Java libraries and one JS library. See dependency-inventory.csv.
- Live advisory lookup attempted against api.osv.dev; DNS resolution failed. **CVE status unknown for all components.** No zero-vulnerability claim is made. Test/build dependencies, OS, JDK and MySQL server are outside this runtime inventory.

## Controls observed

BCrypt; environment-supplied DB/admin passwords; default-off signup and demo mode; session logout and cookie deletion; HttpOnly/SameSite=Lax session cookie; CSRF default protection; admin endpoint restrictions; ticket ownership checks; disabled-account checks per request; CSP; parameterized account SQL; DOM textContent for ticket rendering; local-only bind address. These are source observations, not exhaustive runtime proofs.

## Findings and priorities

| Priority | Finding | Recommendation |
|---|---|---|
| High before public deployment | Known demo credentials remain usable after demo mode is disabled | Deactivate demo users, use unique passwords and disable public signup unless needed |
| High before public deployment | No TLS or Secure cookie setting; local HTTP is intentional | Use HTTPS reverse proxy and Secure session cookies before external access |
| Medium | No explicit login/signup throttling in reviewed security configuration | Add per-account/IP throttling and monitoring |
| Medium | TicketService permits null actor for internal/test calls | Fail closed for user-facing service calls; separate trusted internal paths and update tests |
| Medium | Password change invalidates current session only | Revoke other sessions on password change and account security events |
| Medium | Dependency advisory status unknown | Run online scanner before publishing/deploying; triage findings and retest upgrades |
| Medium | Ownership unit tests and admin HTTP tests do not prove full role isolation | Add authenticated negative HTTP tests for cross-user reads/history, assignment/status, CSRF, logout and disabled sessions |
| Low | Ticket filtering occurs in memory after repository queries | Scope queries in SQL and add pagination for scale |
| Low | Fresh schema duplicated three index definitions | Duplicate statements removed in release; verify fresh install |

## Reproduce online vulnerability checks

From the project root with internet access and a current Maven/JDK, run:

```powershell
.\mvnw.cmd dependency:tree -DoutputFile=dependency-tree.txt
.\mvnw.cmd org.owasp:dependency-check-maven:check
```

Use a current supported Dependency-Check plugin version (pin it for repeatable CI), configure an NVD API key securely if needed, and inspect `target/dependency-check-report.html`. A successful build is not equivalent to no vulnerabilities. Review false positives, transitive dependencies and fixes. The vendored JS file may not be recognized reliably by Maven scanning; use the provided OSV script to query its exact npm version along with packaged Maven coordinates. Run `python scripts/check_osv.py` with Python 3 and network access. It exits nonzero on advisories or lookup failure. The inventory is a snapshot; regenerate it after dependency changes. Neither scan replaces a full deployment security review.
