# Session 11 audit and local acceptance

Uploaded test reports: 47 tests, zero failures/errors/skips. Not rerun here: Maven distribution download failed and MySQL server is unavailable. Existing JAR starts on Java 21 on alternate port 18765; homepage HTTP 200. Existing JAR predates local vendor asset and returned 404 for it. Rebuild from source before use. Actual HTTP 400 verified for empty create body, invalid priority, invalid status filter, title 201 characters and description 5001 characters. Database-dependent request returned generic HTTP 500 as expected without database. Browser automation blocked by administrator policy; no browser E2E claims. JS syntax checks and HTML literal ID checks passed after edits.

Changes: HTML description maxlength 5000; API surfaces field validation messages; closing details invalidates pending requests and clears selection. Existing Java and SQL unchanged. Source archive excludes .git, target, IDE settings and generated reports. No database data changed. Authentication and authorization remain out of scope.

## Run locally (Windows PowerShell)

Use your existing initialized MySQL database. For a fresh database run database/schema.sql, database/views.sql and database/seed.sql in that order; do not rerun seed on an existing database.

```powershell
$env:DB_USERNAME = 'root'
$c = Get-Credential -UserName root -Message 'MySQL password'
$env:DB_PASSWORD = $c.GetNetworkCredential().Password
Remove-Variable c
.\mvnw.cmd clean package
java -jar target\resolveiq-0.0.1-SNAPSHOT.jar
```

Expect 47 tests passing. Open http://localhost:8080. Verify all seven charts, six KPIs, navigation, search/filter combinations, ticket creation, assignment, all status transitions and five audit records. Test invalid employee/ticket IDs (404), invalid transitions (409), invalid fields (400), literal HTML in description, SQL-like search, mobile layout, server interruption/recovery and disconnected internet. Verify vendor asset HTTP 200 and Chart.version 4.4.9. Run database/verify-demo.sql. Do not delete data without backup and reviewing exact ticket IDs.
