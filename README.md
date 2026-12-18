# Churn of Ages

A browser strategy game about the Samudra Manthan. The devas and the asuras churn the cosmic
ocean together, then fight over the treasures that rise from it.

This first piece is the project skeleton and the **deva base camp**: place buildings on the
camp map and upgrade them, with every cost and build timer enforced by the server.

## What's here

| Folder    | What it is |
|-----------|------------|
| `rules/`  | The game rules as plain Java, with no Spring and no database: a function of (state, command, now) that returns the new state and events. Unit tested. |
| `server/` | Spring Boot 4 server. REST command API, MongoDB persistence with optimistic locking on camps. |
| `web/`    | React + TypeScript front end, with Phaser 3 drawing the camp map. Built with Vite. |

The `ai/` module for the rival director, from the design doc's layout, comes with the first raid.

## Run it locally

You need JDK 21, Maven 3.9+, Node 20+ and Docker.

```bash
# 1. MongoDB
docker compose up -d

# 2. The server, on http://localhost:8080
mvn -pl server -am spring-boot:run

# 3. The front end, on http://localhost:5173 (in another terminal)
cd web
npm install
npm run dev
```

Open http://localhost:5173. Your camp is created on the first visit.

Sign-in isn't wired up yet: each browser makes up a random player id and keeps it in local
storage, so clearing site data starts a fresh camp. Sign-in will come from the poker app's
users module.

To use a different MongoDB, set `MONGODB_URI`, for example
`MONGODB_URI=mongodb://localhost:27018/churnofages mvn -pl server -am spring-boot:run`.

## Tests

```bash
mvn test
```

The rules tests run anywhere. The server's API tests start MongoDB in Docker with
Testcontainers, and are skipped when Docker isn't running.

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

All calls except the catalog need an `X-Player-Id` header.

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

- Sign-in reused from the poker app's users module
- Training guardians and sky archers in the barracks
- Rope post workers and the churn meter up to 15%
- The computer-run asura rival (easy difficulty) and its camp
- Live raids on the rival's camp, and replays of its raids on yours
- Kamadhenu rising at the shore altar, claiming it, and its grain bonus
- WebSocket push for finished timers and raid warnings, and the persisted event log
