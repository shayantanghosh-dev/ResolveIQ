#!/usr/bin/env bash
# Use only a reviewed DB connection in a maintenance window. Never seed.
set -euo pipefail
: "${MYSQL_DATABASE:?Choose the target database explicitly}"
: "${MYSQL_USER:?Set the migration user}"
[[ "$MYSQL_DATABASE" =~ ^[a-zA-Z0-9_]+$ ]] || { echo "Invalid database name" >&2; exit 1; }
cd "$(dirname "$0")"
mysql_cmd=(mysql --batch --skip-column-names --host="${MYSQL_HOST:-127.0.0.1}" --port="${MYSQL_PORT:-3306}" --user="$MYSQL_USER" "$MYSQL_DATABASE")
# A single mysql connection holds the DB-scoped lock across every DDL statement.
# MySQL DDL auto-commits: migrations are idempotent; restore/reconcile on failure.
{
  echo "CREATE TABLE IF NOT EXISTS schema_migrations(version VARCHAR(4) PRIMARY KEY, checksum CHAR(64) NOT NULL);"
  echo "SET @migration_lock = GET_LOCK(CONCAT(DATABASE(), ':resolveiq:migrate'), 30);"
  echo "SET @guard = IF(@migration_lock=1, 'SELECT 1', 'SELECT * FROM resolveiq_migration_lock_unavailable'); PREPARE guard FROM @guard; EXECUTE guard; DEALLOCATE PREPARE guard;"
  for file in migrations/*.sql; do
    version="$(basename "$file" | cut -d_ -f1)"
    checksum="$(sha256sum "$file" | cut -d' ' -f1)"
    [[ "$version" =~ ^[0-9]{4}$ ]]
    echo "SET @guard = IF(EXISTS(SELECT 1 FROM schema_migrations WHERE version='$version' AND checksum<>'$checksum'), 'SELECT * FROM resolveiq_migration_checksum_mismatch', 'SELECT 1'); PREPARE guard FROM @guard; EXECUTE guard; DEALLOCATE PREPARE guard;"
    # Scripts are safe to replay (CREATE IF NOT EXISTS, guarded index/column creation).
    cat "$file"
    echo "INSERT IGNORE INTO schema_migrations(version,checksum) VALUES ('$version','$checksum');"
  done
  echo "SELECT RELEASE_LOCK(CONCAT(DATABASE(), ':resolveiq:migrate'));"
} | "${mysql_cmd[@]}"
