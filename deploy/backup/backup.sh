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

. /usr/local/bin/log.sh

hc_ping() {
  [ -n "${HEALTHCHECKS_BACKUP_URL:-}" ] || return 0
  curl -fsS -m 10 --retry 3 -o /dev/null "${HEALTHCHECKS_BACKUP_URL%/}$1" \
    || log WARN backup_ping_failed "Backup ping to Healthchecks.io failed"
}

stamp=$(date -u +%Y-%m-%dT%H%MZ)
name="churn-$stamp.tar.age"
tmp="$DIR/.$name.partial"
work=$(mktemp -d)
finished=0
# What it is doing, for the log if it fails there.
step=setup
on_exit() {
  rm -rf "$tmp" "$work"
  if [ "$finished" != 1 ]; then
    log ERROR backup_failed "Backup failed while: $step" "step=$step" "file=$name"
    # Marks the container unhealthy (healthcheck.sh) until a backup works again.
    date +%s > "$DIR/.last-failure"
    hc_ping /fail
  fi
}
trap on_exit EXIT

started=$(date +%s)
step=dump_mongo
mongodump --quiet --uri "$MONGO_URI" --archive="$work/mongo.archive" --gzip
step=dump_postgres
PGPASSWORD="$(cat /run/secrets/DB_PASSWORD)" \
  pg_dump -h "$PG_HOST" -U "$PG_USER" -d "$PG_DB" -Fc --no-owner -f "$work/postgres.dump"
step=encrypt
tar -C "$work" -cf - mongo.archive postgres.dump | age -r "$BACKUP_AGE_RECIPIENT" > "$tmp"
mv "$tmp" "$DIR/$name"
log INFO backup_written "Backup written" "file=$name" "bytes=$(stat -c %s "$DIR/$name")" "seconds=$(( $(date +%s) - started ))"

# Backup file names from stdin, newest first, past the newest N.
older_than_newest() { { grep -E '^churn-.*\.tar\.age$' || true; } | sort -r | tail -n +"$(( $1 + 1 ))"; }

step=prune_local
ls -1 "$DIR" | older_than_newest "$KEEP_LOCAL" \
  | while read -r old; do rm -f "$DIR/$old"; log INFO backup_pruned "Local backup removed" "file=$old" from=local; done

if [ -n "$REMOTE" ]; then
  folders="daily"
  [ "$(date -u +%u)" = 7 ] && folders="$folders weekly"
  [ "$(date -u +%d)" = 01 ] && folders="$folders monthly"
  for folder in $folders; do
    step=copy_$folder
    rclone copyto "$DIR/$name" "$REMOTE/$folder/$name"
    log INFO backup_copied "Backup copied off the machine" "file=$name" "to=$folder"
  done
  for folder in daily weekly monthly; do
    case $folder in
      daily) keep="${BACKUP_KEEP_DAILY:-7}" ;;
      weekly) keep="${BACKUP_KEEP_WEEKLY:-4}" ;;
      monthly) keep="${BACKUP_KEEP_MONTHLY:-6}" ;;
    esac
    step=prune_$folder
    # 3: the folder isn't there yet (no weekly or monthly backup so far). Anything else means old
    # backups are piling up, which isn't worth failing a good backup over.
    code=0
    files=$(rclone lsf --files-only "$REMOTE/$folder" 2>/dev/null) || code=$?
    if [ "$code" != 0 ]; then
      [ "$code" = 3 ] || log WARN backup_prune_failed "Couldn't list old backups off the machine" "from=$folder" "code=$code"
      continue
    fi
    printf '%s\n' "$files" \
      | older_than_newest "$keep" \
      | while read -r old; do
          rclone deletefile "$REMOTE/$folder/$old"
          log INFO backup_pruned "Old backup removed off the machine" "file=$old" "from=$folder"
        done
  done
fi

date +%s > "$DIR/.last-success"
rm -f "$DIR/.last-failure"
finished=1
log INFO backup_done "Backup done" "file=$name" "seconds=$(( $(date +%s) - started ))"
hc_ping ""
