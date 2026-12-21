#!/bin/bash
# One backup of both databases: mongodump (the game) and pg_dump (accounts) in one tar, encrypted
# with age, kept in /backups and copied off the machine with rclone. Same layout as the Hold'em
# app's backups (its infra/backup/backup.sh), under its own folder in the same bucket.
#
#   BACKUP_AGE_RECIPIENT   age public key ("age1..."), required. Its private key stays off this
#                          machine: without it nobody, this server included, can read a backup.
#   BACKUP_REMOTE          rclone destination, e.g. b2:my-bucket/churn. Empty: local copies only.
#   RCLONE_CONFIG          rclone's config file with the destination's credentials.
#   BACKUP_KEEP_LOCAL      copies kept in /backups (default 3)
#   BACKUP_KEEP_DAILY / _WEEKLY / _MONTHLY   copies kept off the machine (default 7 / 4 / 6)
#   HEALTHCHECKS_BACKUP_URL  pinged when a backup is done, its /fail when one fails. Empty: no ping.
#   MONGO_URI, PG_HOST, PG_DB, PG_USER   where the databases are (defaults: the Compose services)
set -euo pipefail

: "${BACKUP_AGE_RECIPIENT:?Set BACKUP_AGE_RECIPIENT to the age public key backups are encrypted to}"
REMOTE="${BACKUP_REMOTE:-}"
KEEP_LOCAL="${BACKUP_KEEP_LOCAL:-3}"
DIR=/backups
MONGO_URI="${MONGO_URI:-mongodb://mongo:27017/churnofages}"
PG_HOST="${PG_HOST:-postgres}"
PG_DB="${PG_DB:-churnofages}"
PG_USER="${PG_USER:-churnofages}"
export RCLONE_CONFIG="${RCLONE_CONFIG:-/dev/null}"

log() { echo "$(date -u +%Y-%m-%dT%H:%M:%SZ) $*"; }

hc_ping() {
  [ -n "${HEALTHCHECKS_BACKUP_URL:-}" ] || return 0
  curl -fsS -m 10 --retry 3 -o /dev/null "${HEALTHCHECKS_BACKUP_URL%/}$1" \
    || log "Backup ping to Healthchecks.io failed"
}

stamp=$(date -u +%Y-%m-%dT%H%MZ)
name="churn-$stamp.tar.age"
tmp="$DIR/.$name.partial"
work=$(mktemp -d)
finished=0
on_exit() {
  rm -rf "$tmp" "$work"
  if [ "$finished" != 1 ]; then
    # Marks the container unhealthy (healthcheck.sh) until a backup works again.
    date +%s > "$DIR/.last-failure"
    hc_ping /fail
  fi
}
trap on_exit EXIT

started=$(date +%s)
mongodump --quiet --uri "$MONGO_URI" --archive="$work/mongo.archive" --gzip
PGPASSWORD="$(cat /run/secrets/DB_PASSWORD)" \
  pg_dump -h "$PG_HOST" -U "$PG_USER" -d "$PG_DB" -Fc --no-owner -f "$work/postgres.dump"
tar -C "$work" -cf - mongo.archive postgres.dump | age -r "$BACKUP_AGE_RECIPIENT" > "$tmp"
mv "$tmp" "$DIR/$name"
log "Backup written: file=$name bytes=$(stat -c %s "$DIR/$name") seconds=$(( $(date +%s) - started ))"

# Backup file names from stdin, newest first, past the newest N.
older_than_newest() { { grep -E '^churn-.*\.tar\.age$' || true; } | sort -r | tail -n +"$(( $1 + 1 ))"; }

ls -1 "$DIR" | older_than_newest "$KEEP_LOCAL" \
  | while read -r old; do rm -f "$DIR/$old"; log "Local backup removed: file=$old"; done

if [ -n "$REMOTE" ]; then
  folders="daily"
  [ "$(date -u +%u)" = 7 ] && folders="$folders weekly"
  [ "$(date -u +%d)" = 01 ] && folders="$folders monthly"
  for folder in $folders; do
    rclone copyto "$DIR/$name" "$REMOTE/$folder/$name"
    log "Backup copied off the machine: file=$name to=$folder"
  done
  for folder in daily weekly monthly; do
    case $folder in
      daily) keep="${BACKUP_KEEP_DAILY:-7}" ;;
      weekly) keep="${BACKUP_KEEP_WEEKLY:-4}" ;;
      monthly) keep="${BACKUP_KEEP_MONTHLY:-6}" ;;
    esac
    { rclone lsf --files-only "$REMOTE/$folder" 2>/dev/null || true; } \
      | older_than_newest "$keep" \
      | while read -r old; do
          rclone deletefile "$REMOTE/$folder/$old"
          log "Old backup removed off the machine: file=$old from=$folder"
        done
  done
fi

date +%s > "$DIR/.last-success"
rm -f "$DIR/.last-failure"
finished=1
log "Backup done: file=$name"
hc_ping ""
