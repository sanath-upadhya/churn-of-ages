#!/bin/bash
# Restores a backup into both databases on the production server, replacing what is there.
# Run as root from /opt/churn:
#
#   ./scripts/restore-backup.sh <backup.tar.age> <age-key-file>
#
# The backup comes from /backups in the backup container (docker compose cp backup:/backups/... .)
# or from B2 (rclone copy). The key is the private age key from your password manager: put it in
# a file for the restore and delete it afterwards. The game server is stopped while it runs.
set -euo pipefail
cd "$(dirname "$0")/.."

backup="${1:?Usage: restore-backup.sh <backup.tar.age> <age-key-file>}"
key="${2:?Usage: restore-backup.sh <backup.tar.age> <age-key-file>}"
backup=$(realpath "$backup")
key=$(realpath "$key")

ENV_FILE="${CHURN_ENV_FILE:-/etc/churn/churn.env}"
if [ -f "$ENV_FILE" ]; then set -a; . "$ENV_FILE"; set +a; fi
export COMPOSE_FILE=docker-compose.prod.yml
# The version that's running (its tag), or the one given.
export CHURN_VERSION="${CHURN_VERSION:-$(git describe --tags --exact-match 2>/dev/null || true)}"
: "${CHURN_VERSION:?Set CHURN_VERSION to the running release, e.g. v0.1.0}"

read -r -p "This replaces everything in both databases with $(basename "$backup"). Type yes: " answer
[ "$answer" = yes ] || { echo "Stopped."; exit 1; }

docker compose stop server
docker compose run --rm --no-deps \
  -v "$backup":/restore/backup.tar.age:ro -v "$key":/restore/key.txt:ro \
  --entrypoint restore.sh backup
docker compose up --detach --wait server
echo "Restored. The server is running again."
