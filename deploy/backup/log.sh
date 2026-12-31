# Sourced by the backup scripts. One JSON object per line, with the same fields as the game
# server's log (docs/logging.md).
#   log INFO backup_done "Backup done" file=churn-....tar.age bytes=123
# LEVEL, event, message, then any fields. Whole numbers are written as numbers.
json_text() {
  local s=${1//\\/\\\\}
  s=${s//\"/\\\"}
  printf '"%s"' "$(printf '%s' "$s" | tr '\000-\037' ' ')"
}

log() {
  local level=$1 event=$2 message=$3 line field value
  shift 3
  line="{\"@timestamp\":\"$(date -u +%Y-%m-%dT%H:%M:%SZ)\",\"level\":\"$level\",\"service\":\"churn-backup\""
  line+=",\"event\":\"$event\",\"message\":$(json_text "$message")"
  for field in "$@"; do
    value=${field#*=}
    [[ $value =~ ^(0|[1-9][0-9]*)$ ]] || value=$(json_text "$value")
    line+=",\"${field%%=*}\":$value"
  done
  echo "$line}"
}
