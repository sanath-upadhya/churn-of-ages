#!/bin/bash
# Restores one backup made by backup.sh into both databases, replacing what is there.
# Run through scripts/restore-backup.sh, which stops the game server first and mounts:
#   /restore/backup.tar.age   the backup file
#   /restore/key.txt          the age private key (from your password manager; never kept here)
set -euo pipefail
MONGO_URI="${MONGO_URI:-mongodb://mongo:27017/churnofages}"
PG_HOST="${PG_HOST:-postgres}"
PG_DB="${PG_DB:-churnofages}"
PG_USER="${PG_USER:-churnofages}"

work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
age -d -i /restore/key.txt /restore/backup.tar.age | tar -C "$work" -xf -

echo "Restoring MongoDB (the game)..."
mongorestore --quiet --uri "$MONGO_URI" --drop --archive="$work/mongo.archive" --gzip
echo "Restoring PostgreSQL (accounts)..."
PGPASSWORD="$(cat /run/secrets/DB_PASSWORD)" \
  pg_restore -h "$PG_HOST" -U "$PG_USER" -d "$PG_DB" --clean --if-exists --no-owner "$work/postgres.dump"
echo "Restore done."
