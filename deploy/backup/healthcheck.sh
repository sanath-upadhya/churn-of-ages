#!/bin/bash
# Healthy while the newest backup worked and the last good backup (or, before the first one, the
# start) is under 26 hours old. backup.sh writes .last-failure when a backup fails and removes it
# when one works, so a failed backup shows as unhealthy within one check (5 minutes), not a day.
set -eu
if [ -f /backups/.last-failure ]; then
  echo "The last backup failed at $(date -u -d "@$(cat /backups/.last-failure)" +%Y-%m-%dT%H:%M:%SZ)"
  exit 1
fi
newest=0
for f in /backups/.last-success /backups/.started; do
  [ -f "$f" ] && [ "$(cat "$f")" -gt "$newest" ] && newest=$(cat "$f")
done
[ $(( $(date +%s) - newest )) -lt $(( 26 * 3600 )) ]
