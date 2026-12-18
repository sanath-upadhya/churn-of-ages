# Churn of Ages

A browser strategy game about the Samudra Manthan. The devas and the asuras churn the cosmic
ocean together, then fight over the treasures that rise from it.

This first piece is the project skeleton, **sign-in**, and the **deva base camp**: place
buildings on the camp map and upgrade them, with every cost and build timer enforced by the
server. Each signed-in player has their own camp.

## What's here

| Folder    | What it is |
|-----------|------------|
| `rules/`  | The game rules as plain Java, with no Spring and no database: a function of (state, command, now) that returns the new state and events. Unit tested. |
| `server/` | Spring Boot 4 server. REST command API, MongoDB persistence with optimistic locking on camps, sign-in from `auth-starter`. |
| `web/`    | React + TypeScript front end, with Phaser 3 drawing the camp map. Built with Vite. |

The `ai/` module for the rival director, from the design doc's layout, comes with the first raid.

## Run it locally

You need JDK 21, Maven 3.9+, Node 20+ and Docker.

```bash
# 1. MongoDB (the game), PostgreSQL (accounts) and Mailpit (catches the sign-up code emails)
docker compose up -d

# 2. The server, on http://localhost:8080. It needs a key to sign sign-in tokens.
export JWT_SECRET="$(openssl rand -base64 32)"
mvn -pl server -am spring-boot:run

# 3. The front end, on http://localhost:5173 (in another terminal)
cd web
npm install
npm run dev
```

Open http://localhost:5173 and create an account. The 6-digit code email lands in Mailpit's
inbox at http://localhost:8025. Your camp is created the first time you sign in.

To use a different MongoDB, set `MONGODB_URI`, for example
`MONGODB_URI=mongodb://localhost:27018/churnofages mvn -pl server -am spring-boot:run`.

## Sign-in

Sign-in is the auth module published from the Texas Hold'em Poker repo, used as a dependency
rather than copied:

- Server: `com.sanathupadhya:auth-starter` (Maven Central, version in the root `pom.xml`). It
  serves `/api/auth/*`: login by username or email with a failed-login limit, two-step sign-up
  with an emailed 6-digit code, and password reset. It signs access tokens (JWT, HS256) whose
  subject is the account id, and checks on every request that the account still exists and
  isn't locked. `server/.../security/SecurityConfig.java` wires it in.
- Web: `@sanath-upadhya/auth` and `@sanath-upadhya/ui` (npm) for the sign-in, sign-up,
  verify-code and forgot-password screens, in the game's palette (`web/src/index.css`).

The starter keeps accounts and pending sign-up codes in PostgreSQL (its own tables, created by
its Flyway migrations on start). The game itself stays in MongoDB: a camp's `ownerId` is the
account id from the token.

Settings (environment variables):

| Variable | Needed | What |
|----------|--------|------|
| `JWT_SECRET` | Always | Signs sign-in tokens, at least 32 bytes: `openssl rand -base64 32`. Never commit it. Changing it signs everyone out. |
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | Production | PostgreSQL for accounts. Defaults match `docker-compose.yml`. |
| `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`, `MAIL_STARTTLS=true`, `MAIL_FROM` | Production | SMTP relay for the code emails (for example Brevo). Defaults send to the local Mailpit. |
| `TOKEN_TTL` | Optional | How long a sign-in lasts, default `12h`. |

## Tests

```bash
mvn test
```

The rules tests run anywhere. The server's API and sign-in tests start MongoDB and PostgreSQL
in Docker with Testcontainers, and are skipped when Docker isn't running.

`cd web && npm run build` type-checks and builds the front end.

## How timers work

Nothing ticks on the server. A building stores `upgradeFinishesAt`, and each resource stores
an amount, a rate per hour and the time it was last settled (`asOf`). On every read and
every command, the server settles the camp: it applies every build that finished before now,
in order, accruing resources at the rate in force between them. So a field that finished an
hour ago has produced exactly one hour of grain, whether the player looked once or a hundred
times.

The browser counts down from the server's finish times and asks the server again when a
timer runs out. It never decides an outcome.

## API

All calls except the catalog and `/api/auth/*` need a sign-in token:
`Authorization: Bearer <accessToken>`, from `POST /api/auth/login`
(`{"login", "password"}`) or the end of sign-up (`POST /api/auth/register`, then
`POST /api/auth/register/verify` with the emailed code). Without one the answer is `401`.

| Call | What it does |
|------|--------------|
| `GET /api/state` | The player's camp, settled to now, plus any events that settling caused. |
| `POST /api/commands` | Send a command. Returns the same shape as `/api/state`, or `409` with a reason code when the rules refuse it. |
| `GET /api/catalog` | Building sizes, costs, build times, production and limits per Sabha level. |

Commands:

```json
{ "type": "PLACE_BUILDING", "payload": { "buildingType": "FIELDS", "x": 2, "y": 3 } }
{ "type": "UPGRADE_BUILDING", "payload": { "buildingId": "b2" } }
```

Refusal codes: `OUT_OF_BOUNDS`, `OVERLAPS`, `LIMIT_REACHED`, `BUILDER_BUSY`,
`ALREADY_UPGRADING`, `MAX_LEVEL`, `CAPPED_BY_SABHA`, `NOT_ENOUGH_RESOURCES`, `UNKNOWN_BUILDING`.

## The base camp today

- Map of 24 by 16 tiles, with the Sabha in the middle at level 1.
- Six buildings: Sabha, fields, timber yard, barracks, wall segments and rope post, each with
  three levels. The Sabha caps every other building's level and sets storage.
- Two resources, grain and timber, starting at 500 each.
- One builder: one building under construction at a time.
- Costs and timers live in `rules/src/main/java/com/churnofages/rules/catalog/BuildingCatalog.java`.
  They're starting values to tune in playtests.
- Art is placeholder shapes in a Pattachitra-inspired palette.

## Still to do for the first chapter

From the design doc's first playable version:

- Training guardians and sky archers in the barracks
- Rope post workers and the churn meter up to 15%
- The computer-run asura rival (easy difficulty) and its camp
- Live raids on the rival's camp, and replays of its raids on yours
- Kamadhenu rising at the shore altar, claiming it, and its grain bonus
- WebSocket push for finished timers and raid warnings, and the persisted event log
