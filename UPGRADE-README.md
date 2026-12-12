# ResolveIQ authentication and interface upgrade

Keep your existing MySQL database. This update requires the existing users table and ticket history migration already used by your working admin login. Do not rerun schema.sql or seed.sql on your existing database.

Stop the running server. In PowerShell, from this project directory, retain DB_USERNAME, DB_PASSWORD and your existing ADMIN_PASSWORD environment settings. Enable local testing:

```powershell
$env:RESOLVEIQ_DEMO_MODE="true"
$env:RESOLVEIQ_SIGNUP_ENABLED="true"
.\mvnw.cmd clean package
java -jar target\resolveiq-0.0.1-SNAPSHOT.jar
```

Open http://localhost:8080. Admin: admin / existing password. Employee01 and employee02 (lowercase usernames employee01, employee02): Employee@2026. technician01 and technician02: Technician@2026. Demo accounts use existing seeded employee and technician IDs 1 and 2; occupied or missing profiles are skipped, existing passwords are never overwritten. Inspect admin account settings if an account is missing.

Signup creates a new employee profile and account transactionally; it cannot create privileged roles. Public signup is disabled by default. Demo mode is disabled by default; turning it off does not delete previously created accounts. Deactivate demo accounts in admin settings before any deployment. Never deploy shared demo passwords.

Manual verification: login each role; create a ticket as employee01; verify employee02 cannot read it; assign as admin; verify only the assigned technician can access it; update status; close as employee; verify non-admin cannot access /api/users; sign out and verify protected pages redirect; register a fresh employee and verify duplicate email/username is rejected; verify signup fails without CSRF. Run the existing Maven tests as well. This package has not been integration-tested against your database.
