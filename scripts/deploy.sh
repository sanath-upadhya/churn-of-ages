#!/bin/bash
# Deploys a released version of Churn of Ages on the production server, beside the Hold'em app.
# Run as root from the checkout on the server (/opt/churn); docs/hosting.md has the setup.
#
#   ./scripts/deploy.sh            the newest release (the highest version tag, like v0.1.0)
#   ./scripts/deploy.sh v0.1.0     a given release (also how to go back to an earlier one)
#
# A release is a version tag vMAJOR.MINOR.PATCH on main; pushing it runs CI and then builds the
# images (.github/workflows/release.yml). Merges to main alone aren't released.
#
# Steps:
#   1. Check out the release's tag, then go on with that tag's copy of this script.
#   2. Pull its images (a tag whose release images aren't built yet stops here). With
#      CHURN_OPENBAO=true, copy the secrets from OpenBao into their volume (secrets-init).
#   3. Back up both databases with the new release's backup image, if the backup service runs.
#   4. Start or update everything (docker compose up --wait: waits until each is healthy).
#
# HTTPS isn't part of this deploy: Caddy, which serves every site on the server, has its own repo
# (sanath-upadhya/server-edge, /opt/server-edge) with this site's file, caddy/sites/churn.caddy.
# It forwards to the web container on 127.0.0.1:CHURN_PORT whatever version runs here.
#
# Settings come from /etc/churn/churn.env (or CHURN_ENV_FILE); the variables are listed at the top
# of docker-compose.prod.yml. Secrets are files in /etc/churn/secrets, or, with CHURN_OPENBAO=true,
# in the server's shared OpenBao (docker-compose.openbao.yml); never in churn.env.
set -euo pipefail

cd "$(dirname "$0")/.."

ENV_FILE="${CHURN_ENV_FILE:-/etc/churn/churn.env}"
if [ -f "$ENV_FILE" ]; then
  set -a
  # shellcheck disable=SC1090
  . "$ENV_FILE"
  set +a
else
  echo "Note: $ENV_FILE not found; using the current environment." >&2
fi
# Set here, not taken from the shell: a root shell that ran Hold'em's `holdem` has its own.
if [ "${CHURN_OPENBAO:-}" = true ]; then
  export COMPOSE_FILE=docker-compose.prod.yml:docker-compose.openbao.yml
else
  export COMPOSE_FILE=docker-compose.prod.yml
fi
unset COMPOSE_PROJECT_NAME
log() { echo "==> $*"; }

# 1. The release to run.
if [ -z "${CHURN_DEPLOY_CHECKED_OUT:-}" ]; then
  git fetch --quiet --tags --force origin
  want="${1:-$(git tag -l 'v*' --sort=-v:refname | grep -E '^v[0-9]+\.[0-9]+\.[0-9]+$' | head -1)}"
  if [ -z "$want" ]; then
    echo "No release yet: push a version tag first (docs/hosting.md, Releases)." >&2
    exit 1
  fi
  log "Checking out $want"
  git -c advice.detachedHead=false checkout --quiet "$want"
  CHURN_DEPLOY_CHECKED_OUT=1 exec ./scripts/deploy.sh "$want"
fi
export CHURN_VERSION="$1"

if [ "${CHURN_OPENBAO:-}" = true ]; then
  LOGIN="${CHURN_OPENBAO_LOGIN_DIR:-/etc/churn/openbao}"
  for f in churn-init-role-id churn-init-secret-id; do
    if [ ! -s "$LOGIN/$f" ]; then
      echo "$LOGIN/$f is missing or empty (docs/hosting.md, Secrets in OpenBao)." >&2
      exit 1
    fi
  done
else
  SECRETS="${CHURN_SECRETS_DIR:-/etc/churn/secrets}"
  for f in JWT_SECRET DB_PASSWORD MAIL_PASSWORD; do
    if [ ! -s "$SECRETS/$f" ]; then
      echo "$SECRETS/$f is missing or empty (docs/hosting.md, Secrets)." >&2
      exit 1
    fi
  done
fi

# 2. Images.
log "Pulling the images for $CHURN_VERSION"
if ! docker compose pull --quiet; then
  echo "No released images for $CHURN_VERSION yet: its \"Release images\" run on GitHub failed or" >&2
  echo "hasn't finished. Wait for it, or deploy the release before it." >&2
  exit 1
fi

# The secrets, before the backup below needs DB_PASSWORD: from OpenBao into the openbao-secrets
# volume, so a secret changed in OpenBao reaches the game with this deploy.
if [ "${CHURN_OPENBAO:-}" = true ]; then
  log "Copying the secrets from OpenBao"
  docker compose --profile openbao-init run --rm --no-deps -T secrets-init
fi

# 3. Backup before anything changes (sign-in's database migrations run when the server starts).
# It runs in a one-off container from the new release's backup image, not the running one, so a
# fix to the backup itself (like v0.2.0's newer age) already applies to this backup.
if [ -n "$(docker compose ps --status running --quiet backup 2>/dev/null)" ]; then
  log "Backing up both databases"
  docker compose run --rm --no-deps -T --entrypoint backup.sh backup
else
  log "No backup service running yet (first deploy?)"
fi

# 4. Start or update.
log "Starting $CHURN_VERSION"
docker compose up --detach --wait --remove-orphans

DOMAIN="${CHURN_DOMAIN:-churn.sanathupadhya.com}"
log "Deployed $CHURN_VERSION: https://$DOMAIN"
docker compose ps
