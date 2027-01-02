# Hosting

Churn of Ages runs on the same server as the Texas Hold'em app, at
**https://churn.sanathupadhya.com**. The two stay apart: Churn of Ages is its own Docker Compose
project (`churn`) with its own MongoDB and PostgreSQL, its own backups and its own deploys. The only
thing they share is the server's Caddy, which owns ports 80 and 443 and forwards this site's name
to it, with its own Let's Encrypt certificate. Caddy has its own repo, `sanath-upadhya/server-edge`
(checked out at `/opt/server-edge`), with one site file per site.

```
browser ──https──> Caddy (server-edge project, host network)
                     ├── poker.sanathupadhya.com ──> Hold'em
                     └── churn.sanathupadhya.com ──> 127.0.0.1:3200  web (nginx)
                                                         ├── /api ──> server (Spring Boot)
                                                         │              ├── mongo     (the game)
                                                         │              └── postgres  (accounts)
                                                         └── the built client
                                                     backup ──> B2, nightly
```

| Piece | Where |
|---|---|
| Images | `ghcr.io/sanath-upadhya/churn-of-ages-{server,web,backup}`, built for a version tag (`.github/workflows/release.yml`) |
| Compose file | `docker-compose.prod.yml` (standalone; `docker-compose.yml` is for local databases only) |
| Checkout on the server | `/opt/churn` |
| Settings | `/etc/churn/churn.env` (settings only, mode 600) |
| Secrets | `/etc/churn/secrets/` (`JWT_SECRET`, `DB_PASSWORD`, `MAIL_PASSWORD`), or with `CHURN_OPENBAO=true` the server's shared OpenBao, `secret/churn` ([Secrets in OpenBao](#secrets-in-openbao)) |
| Caddy site file | `caddy/sites/churn.caddy` in `sanath-upadhya/server-edge`; a change there goes live with that repo's `scripts/deploy.sh`, not with a release here |
| Live socket | `/api/ws`; Caddy passes WebSockets on as is, nginx's `location = /api/ws` adds the upgrade headers. Only `https://<CHURN_DOMAIN>` pages may open it (`GAME_ORIGIN`). A deploy drops open sockets and browsers reconnect; a Caddy reload gives them up to 5 minutes on the old config (`stream_close_delay 5m`) |
| Deploy | `scripts/deploy.sh [vX.Y.Z]` |
| Restore | `scripts/restore-backup.sh <backup> <age-key-file>` |

## Memory

Every container has a limit; they add up to about 1.7 GB.

| Container | Limit | Note |
|---|---|---|
| server | 768 MB | JVM heap up to 75% of it (`-XX:MaxRAMPercentage=75`): about 576 MB |
| mongo | 512 MB | cache capped at 256 MB (`--wiredTigerCacheSizeGB 0.25`) |
| postgres | 256 MB | accounts only |
| web | 64 MB | nginx |
| backup | 128 MB | idle except at 04:00 UTC |

With the Hold'em app's limits trimmed to about 5.1 GB (its own repo), the server's 7.8 GB leaves
about 1 GB for the system, plus 2 GB of swap. Limits are ceilings, not reserved memory: in a local
test the whole stack used about 0.6 GB after start.

## First-time setup

Everything here runs on the server as root (`sudo -i`), after the Hold'em app is set up
(its `docs/vps-setup.md`) and Caddy runs from `sanath-upadhya/server-edge` (its README).

### 1. DNS

In Cloudflare, add records for `churn` pointing at the same server as `poker`, both **DNS only**
(grey cloud), like Hold'em's:

| Type | Name | Value |
|---|---|---|
| A | `churn` | the server's IPv4 |
| AAAA | `churn` | the server's IPv6, if it has one |

Check from your computer: `dig +short churn.sanathupadhya.com` prints the server's address.

### 2. Mail (Brevo)

The code emails go through the same Brevo account and SMTP login as Hold'em's. Brevo has only
`poker.sanathupadhya.com` authenticated, so either:

- **Recommended:** in Brevo, **Senders, domains & dedicated IPs › Domains › Add a domain**:
  `churn.sanathupadhya.com`, and add the DNS records it shows in Cloudflare (DNS only). Once it shows
  authenticated, send from `no-reply@churn.sanathupadhya.com` (the default `MAIL_FROM`).
- **For now:** set `MAIL_FROM=Churn of Ages <no-reply@poker.sanathupadhya.com>` in churn.env.

Both apps share Brevo's daily sending limit.

### 3. The code

```bash
git clone https://github.com/sanath-upadhya/churn-of-ages.git /opt/churn
```

### 4. Secrets

Owned by uid 10001, the user the game server runs as, so only it (and root) can read them.
Paste the Brevo SMTP key with nano so it stays out of the shell's history; it's the same key as
`/etc/holdem/mail/smtp-password`.

```bash
install -d -m 700 /etc/churn /etc/churn/secrets
cd /etc/churn/secrets
openssl rand -base64 32 | tr -d '\n' > JWT_SECRET
openssl rand -base64 24 | tr -d '\n' > DB_PASSWORD
cp /etc/holdem/mail/smtp-password MAIL_PASSWORD     # or: nano MAIL_PASSWORD
chown 10001:10001 JWT_SECRET DB_PASSWORD MAIL_PASSWORD
chmod 400 JWT_SECRET DB_PASSWORD MAIL_PASSWORD
```

Changing `JWT_SECRET` later signs every player out. `DB_PASSWORD` is set when the PostgreSQL volume
is first created; changing the file afterwards doesn't change the database's password.

### 5. Settings

```bash
install -m 600 /dev/null /etc/churn/churn.env
nano /etc/churn/churn.env
```

```bash
CHURN_DOMAIN=churn.sanathupadhya.com

# Email through Brevo's SMTP relay (STARTTLS on 587). The same login as in /etc/holdem/holdem.env.
MAIL_HOST=smtp-relay.brevo.com
MAIL_USERNAME=THE-LOGIN-FROM-BREVO
# MAIL_FROM=Churn of Ages <no-reply@churn.sanathupadhya.com>   (the default; see step 2)

# Backups: the same age public key and bucket as Hold'em, in their own folder.
BACKUP_AGE_RECIPIENT=age1...the same public key as BACKUP_AGE_RECIPIENT in holdem.env...
BACKUP_REMOTE=b2:YOUR-BUCKET-NAME/churn
# BACKUP_RCLONE_CONFIG=/etc/holdem/rclone.conf   (the default: Hold'em's B2 credentials)
# BACKUP_AT=04:00
# HEALTHCHECKS_BACKUP_URL=https://hc-ping.com/...   (optional; a new check in Healthchecks.io)
```

### 6. The images

GHCR makes new packages private. After the first release (below) has built, open each of
`churn-of-ages-server`, `-web` and `-backup` under **github.com/sanath-upadhya › Packages ›
Package settings › Change visibility** and make it public, as with Hold'em's images. (Or keep them
private and run `docker login ghcr.io` on the server with a token that has `read:packages`.)

### 7. First deploy

```bash
cd /opt/churn
./scripts/deploy.sh
```

It checks out the newest release, pulls its images, starts MongoDB and PostgreSQL, then the server
(sign-in's database tables are created on its first start), the web container and the backup
service, and waits until each is healthy. Caddy (server-edge) already has this site's file and
asks Let's Encrypt for the certificate once DNS points here and the web container answers.

Then, from your computer:

```bash
curl -sI https://churn.sanathupadhya.com | head -1        # HTTP/2 200
curl -s https://churn.sanathupadhya.com/health            # {"status":"UP",...}
```

Open the site, create an account (the code email arrives within seconds; Brevo's Transactional ›
Logs shows it if not), and play.

### 8. Check the backups

```bash
cd /opt/churn && export COMPOSE_FILE=docker-compose.prod.yml
set -a; . /etc/churn/churn.env; set +a; export CHURN_VERSION=$(git describe --tags --exact-match)
docker compose exec backup backup.sh                       # one backup now, copied to B2
```

Then do one test restore (below) while there's nothing to lose.

## Releases

A release is a version tag `vMAJOR.MINOR.PATCH` on main. Pushing it runs CI again and then builds
and pushes the three images:

```bash
git checkout main && git pull
git tag -a v0.1.0 -m "First playable chapter"
git push origin v0.1.0
```

Watch **Actions › Release images**; when it's green, deploy.

## Deploying

```bash
ssh holdem
sudo -i
/opt/churn/scripts/deploy.sh            # the newest release
/opt/churn/scripts/deploy.sh v0.1.0     # a given one, also to go back
```

It backs up both databases first, with the new release's backup image. The site is down for about
20 to 40 seconds while the server restarts; no progress is lost, since the server settles every
timer by the clock. Going back to an older release works unless a newer one changed the account
tables (sign-in's migrations only go forward): then restore the backup taken before the deploy.

## Secrets in OpenBao

The three secrets can live in the server's shared OpenBao (run by `sanath-upadhya/server-edge`, its
README's "OpenBao") instead of in `/etc/churn/secrets`. They're in `secret/churn` as `jwt-secret`,
`db-password` and `mail-password`, and Churn of Ages logs in with its own AppRole, `churn-init`,
which can read only that. Its login is in `/etc/churn/openbao` (root only). Both were set up by
the OpenBao root session.

With `CHURN_OPENBAO=true` in `/etc/churn/churn.env`, `scripts/deploy.sh` adds
`docker-compose.openbao.yml`: before each deploy its one-off `secrets-init` container reads the
secret and writes the three files into the Docker volume `churn_openbao-secrets` (owner uid 10001,
mode 400), which the server, PostgreSQL and the backup read at `/run/secrets` under the same names
as before. The volume keeps them across restarts and reboots, so OpenBao only has to be up during
a deploy. To change a secret, change it in OpenBao and deploy again.

Switching over, once, as root on the server:

1. Deploy a release that has this change, as usual (nothing changes yet). Then check that
   OpenBao has the same values as the files. This copies them into the new volume, which nothing
   uses yet, and compares; each line should end with `same`:

   ```bash
   cd /opt/churn && unset COMPOSE_FILE COMPOSE_PROJECT_NAME && set -a && . /etc/churn/churn.env && set +a
   ```
   ```bash
   CHURN_VERSION=check docker compose -f docker-compose.prod.yml -f docker-compose.openbao.yml --profile openbao-init run --rm --no-deps -T secrets-init
   ```
   ```bash
   docker run --rm -v churn_openbao-secrets:/new:ro -v /etc/churn/secrets:/old:ro alpine sh -c 'for f in JWT_SECRET DB_PASSWORD MAIL_PASSWORD; do [ "$(cat /old/$f)" = "$(cat /new/$f)" ] && echo "$f same" || echo "$f DIFFERENT"; done'
   ```

2. Add `CHURN_OPENBAO=true` to `/etc/churn/churn.env` and deploy (`./scripts/deploy.sh`). The log
   shows "Copying the secrets from OpenBao" and "Wrote 3 secret file(s)".
3. Sign in at `https://churn.sanathupadhya.com`.
4. Once it has run for a few days, remove `/etc/churn/secrets`. Until then, going back is: remove
   the line and deploy again.

## Backups and restoring

Nightly at 04:00 UTC (`BACKUP_AT`), the backup service writes `mongodump` (the game) and `pg_dump`
(accounts) into one tar, encrypts it to the age public key and copies it to `BACKUP_REMOTE`:
`daily/` (7 kept), Sunday's also to `weekly/` (4), the 1st of the month's also to `monthly/` (6).
The newest 3 stay on the server too. A failed backup is tried again an hour later. The container
is unhealthy as soon as a backup fails (until one works again), and when the last good backup is
over 26 hours old; `docker compose ps backup` shows it, and the healthcheck's output says when the
last one failed.

The image carries age v1.3.2 from age's own GitHub release (pinned by SHA-256 in
`deploy/backup/Dockerfile`), because the backup key is a post-quantum one (`age1pq1...`) and age
reads those only from v1.3.0 on. Classic `age1...` keys work too.

To restore (this replaces both databases):

```bash
cd /opt/churn
rclone --config /etc/holdem/rclone.conf copy b2:YOUR-BUCKET-NAME/churn/daily/churn-2026-12-20T0400Z.tar.age /root/
nano /root/age-key.txt              # paste the private key from your password manager
./scripts/restore-backup.sh /root/churn-2026-12-20T0400Z.tar.age /root/age-key.txt
rm /root/age-key.txt
```

It asks you to type `yes`, stops the game server, restores both databases and starts it again.

## Logs and alerts

The Hold'em app's Grafana collects this project's logs too ("Hold'em logs", `project="churn"`),
shows its containers' memory and CPU ("Server and containers"), and alerts by email and Telegram
when https://churn.sanathupadhya.com stops answering or its certificate is close to expiring
(its `PROBE_CHURN_URL` setting). Every line is JSON
with named events; [logging.md](logging.md) lists the events and fields to alert on. By hand:

```bash
cd /opt/churn && export COMPOSE_FILE=docker-compose.prod.yml CHURN_VERSION=$(git describe --tags --exact-match)
set -a; . /etc/churn/churn.env; set +a
docker compose ps
docker compose logs --since 30m server
docker compose logs --since 24h --no-log-prefix server | grep '^{' | jq -c 'select(.level == "ERROR")'
```
