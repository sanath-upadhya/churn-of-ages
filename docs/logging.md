# Logging

What the game logs and what alerts can be built on. In production every container except the two
databases writes one JSON object per line to its output, which Docker keeps and the log collector
reads ([hosting.md](hosting.md), Logs and alerts). Alerts should key on the fields below, above all
`event` and `level`, and never on the wording of `message`, which may change.

## Fields

| Field | On | What |
|-------|----|------|
| `@timestamp`, `level`, `message` | Every line | When, how bad (see Levels), and what happened in words. |
| `service` | Every line | `churn-server`, `churn-web` (nginx) or `churn-backup`. |
| `event` | Every line listed below | The stable name of what happened. Lines from libraries that have none only have a `logger_name`. |
| `version` | Server | The release running, such as `v0.1.0`. |
| `requestId` | Anything during a request | The same id on nginx's line, the server's request line and everything logged in between. Also sent back as `X-Request-Id`. |
| `playerId` | Anything about one player | Their account id. The game never logs names or email addresses; the sign-in library's own `Login failed` line does hold the username typed (an email address is masked). |
| `stack_trace` | Server, with an exception | The cause first, cut at 8,000 characters so Docker never splits the line. |
| `method`, `path`, `status`, `duration_ms`, `ip` | `http_request` | The request, without its query string. A live socket's line comes when it closes, so its `duration_ms` is how long it was open: leave `/api/ws` out of anything about slowness. |

## Levels

- **ERROR**: something is broken, or a player lost something they paid for or won. Alert on every one.
- **WARN**: something failed but was retried, refused or got by. Alert when there are many.
- **INFO**: the game working as it should. Alert, if at all, when an event stops or jumps.

A player's mistake, or anything else a browser can cause on purpose, is never ERROR.

## Events from the server

Named in `server/.../logging/LogEvent.java`, each always at the same level. A test checks this table.

| Event | Level | What happened | Other fields |
|-------|-------|---------------|--------------|
| `raid_payout_failed` | ERROR | A raid was saved as finished but its losses, loot or treasure weren't all applied. Nothing tries again. | `raidId`, `step` (`raider_camp`, `rival_camp`, `treasure`) |
| `rival_raid_apply_failed` | ERROR | The campaign moved on but the player's camp wasn't brought in line. Treasures and poison are put right on the next read; the damage of the rival's raids (`raids` above 0) isn't. | `raids`, `step` |
| `paid_without_effect` | ERROR | The camp paid for something that then didn't happen. | `step` (`rope_shift`, `offering`, `mohini`, `cleansing`), `grain` for a rope shift |
| `grain_refund_failed` | ERROR | A rope shift lost a race and its grain couldn't be given back. | `grain` |
| `campaign_restart_incomplete` | ERROR | A new campaign started but the old camp wasn't replaced. | `step` |
| `raid_step_failed` | WARN | A running raid couldn't be stepped. Tried again 200 ms later. | |
| `raid_step_stuck` | ERROR | The same raid has now failed for a minute or more. Logged once a minute. | `failures`, `failing_seconds` |
| `live_push_failed` | WARN | A player's state couldn't be read and pushed. Tried again 5 s later. | |
| `live_push_stuck` | ERROR | The same player's pushes have now failed for a minute or more. Logged once a minute. | `failures`, `failing_seconds` |
| `socket_error` | ERROR | A live socket's sign-in couldn't be checked, most likely because PostgreSQL didn't answer. | |
| `save_conflict` | WARN | A change was given up after three tries because others kept landing first. The player sees "Try again". | `error` |
| `login_blocked` | WARN | A sign-in was turned away: too many failures, or a locked account. | `outcome`, `ip` |
| `client_error` | WARN | The game crashed in a player's browser. At most 10 a minute from one player. | `kind`, `page`, `error`, `client_stack` |
| `command_refused` | INFO | The rules refused a command. Normal play, but a jump in one `reason` points at a bug. | `reason` |
| `bad_request` | INFO | A request made no sense. | `error` |
| `socket_refused` | INFO | A live socket frame was refused. | `reason` |
| `socket_opened` | INFO | A live socket signed in. | `tabs` |
| `socket_closed` | INFO | It closed. 4401 is an expired sign-in, 4409 too many tabs. | `code`, `open_seconds` |
| `login_failed` | INFO | A wrong password or unknown name. | `outcome`, `ip` |
| `login_succeeded` | INFO | | `outcome`, `ip` |
| `server_started` | INFO | The server is ready. A start with no `server_stopping` before it was a crash. | `duration_ms` |
| `server_stopping` | INFO | An orderly stop, as in a deploy. | |
| `raids_resumed` | INFO | After a start: how many raids were still running. | `raids` |
| `camp_created` | INFO | A new player's first visit. | |
| `campaign_created` | INFO | The same, for their campaign. | |
| `campaign_restarted` | INFO | A new campaign after the finale. | `difficulty` |
| `chapter_advanced` | INFO | A player reached a new chapter. | `chapter` |
| `treasure_claimed` | INFO | A raid took the treasure. | `treasure` |
| `raid_started` | INFO | | `raidId`, `target` |
| `raid_finished` | INFO | A raid ended and was paid out in full. | `raidId`, `target`, `victory` |
| `rival_raids_played` | INFO | The rival raided a player's camp. | `raids` |

Lines written by libraries get a name too (`LibraryLogFields.java`), because their wording is all
they'd have otherwise:

| Event | Level | What happened |
|-------|-------|---------------|
| `http_request` | INFO, or WARN for a 5xx | One per request, except health checks. |
| `unhandled_error` | ERROR | A request failed with an exception nothing expected; the player got a 500. |
| `scheduled_job_failed` | ERROR | A scheduled job threw. It runs again at its next turn. |
| `server_start_failed` | ERROR | The server couldn't start. |
| `email_failed` | WARN | A sign-up or reset code couldn't be sent, so that player can't get in. |
| `health_check_failed` | WARN | A database didn't answer the health check. Every 10 s while it lasts. |

## Events from nginx

`http_request`, INFO or WARN for a 5xx, with the fields above and `upstream_status`, the server's own
answer (empty when it gave none, and for files nginx serves itself). A 502 or 504 here means the server didn't answer; a
deploy causes some for 20 to 40 seconds. nginx's error log stays plain text.

## Events from the backup

| Event | Level | What happened | Other fields |
|-------|-------|---------------|--------------|
| `backup_failed` | ERROR | | `step`: where it stopped, such as `dump_mongo`, `encrypt`, `copy_daily` |
| `backup_retry_scheduled` | WARN | It tries again in an hour. | |
| `backup_prune_failed` | WARN | Old backups off the machine couldn't be listed, so they pile up. | `from`, `code` |
| `backup_ping_failed` | WARN | Healthchecks.io couldn't be reached. | |
| `backup_done` | INFO | The backup worked, copies included. Alert when there hasn't been one for 26 hours. | `file`, `seconds` |
| `backup_scheduled`, `backup_written`, `backup_copied`, `backup_pruned` | INFO | The steps along the way. | |

The tools it runs (`mongodump`, `pg_dump`, `age`, `rclone`) print their own errors as plain text just
before `backup_failed`.

## Adding a log line

In the server, add an event to `LogEvent` with its level, list it here, and write
`LogEvent.RAID_STARTED.on(log).addKeyValue("raidId", id).log("A raid started")`. Don't add `playerId`:
it's already on every line logged during a request, a raid step or a push (`LogContext`). Text from
outside goes through `LogContext.clean`. Never log tokens, codes, passwords, names or emails.

Locally the server prints plain lines with the fields at the end. For the JSON, set
`LOGGING_STRUCTURED_FORMAT_CONSOLE=logstash`.
