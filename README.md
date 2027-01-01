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

## Hosting

Production runs beside the Texas Hold'em app on the same server, behind the server's Caddy
(repo `sanath-upadhya/server-edge`), at
https://churn.sanathupadhya.com: version tags build images, `scripts/deploy.sh` runs them, and
backups go to B2 nightly. Setup, releases, deploys and restores: [docs/hosting.md](docs/hosting.md).
What it logs, and the events to alert on: [docs/logging.md](docs/logging.md).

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

## Art

The camp and raid maps draw each building, troop, the champion and the Agneyastra's blast from
SVG files in `web/public/art/pattachitra/`, in a Pattachitra-inspired style. They're made by a Python
script that uses the map's own tile maths (56 by 28 pixel tiles), so each drawing lines up with
its footprint:

```bash
python3 tools/art/export.py
```

It needs only Python 3, and writes the SVG files and `web/src/game/artManifest.ts`, which says
where each drawing's anchor sits (a building's back corner, a fighter's feet). Change the
drawings in `tools/art/camp_art.py` and `tools/art/characters.py`, then run it again.

The browser tab icon (a gold amrita pot on a deep blue square) comes from `tools/art/favicon.py`,
which writes `web/public/favicon.svg`, `favicon.ico` and `apple-touch-icon.png`. The SVG needs only
Python 3; the ICO and PNG also need `cairosvg` and Pillow.

The asura rival's camp has its own drawings in `tools/art/asura_art.py`, exported with an
`asura-` prefix (`asura-sabha-0`, `asura-barracks`, `asura-rope-post-rest` and so on): same
footprints and anchors as the deva buildings, in basalt, maroon, iron and ember, and its rope
post shows Vasuki's head, which the asuras held in the churn. The raid map uses them for the
rival's camp; a replay of the rival's raid shows your deva camp as before. The shore altar and
the scaffolding are shared. The asura frames for the Sabha's banner, the crops and the rearing
head (`asura-rope-post-pull-1` to `-3`) are exported but not played yet, since the raid map
doesn't animate buildings.

### Art styles

Players will be able to pick the art style the game draws in (`web/src/game/artStyles.ts` lists
them). Pattachitra has every drawing. Another style keeps its drawings in its own folder beside
it, `web/public/art/<style>/`, under the same file names and at the same sizes and anchors, so
the map code never changes. Any drawing a style doesn't have yet falls back to Pattachitra.
`tools/art/style_files.py` lists what each style has in `web/src/game/artStyleFiles.ts` (the
exporters run it). The map's own colours (sea, ground, grid, cliffs) come from
`web/src/game/mapPalette.ts`, one palette per style. A style shows in the picker only once it is
marked ready, and a test then fails if it is missing any camp or raid drawing.

Warli, the second style, is ready: it has every drawing, story cards included, and players can
pick it from the user menu. It is drawn in
`tools/art/warli/` and exported with:

```bash
python3 tools/art/export_warli.py
```

Each Warli file copies the viewBox and pixel size of its Pattachitra twin, so it lands on the
same footprint and anchor. The rope post keeps its count disc where the game writes the number
(`ROPE_PLAQUE`).

Gond, the third style, is ready: players can pick it from the user menu. It is drawn in
`tools/art/gond/` (bright flat colour, ink outlines, dot and fish-scale patterns on buildings,
flat fighters so raids stay readable) and exported with:

```bash
python3 tools/art/export_gond.py
```

It has every drawing, story cards included. Its files carry the `<pattern>`s they use in their
own `<defs>`.

It also exports animation frames. The camp map plays these (`web/src/game/animation.ts`):
the four crop stages (`fields-0` to `fields-3`) loop on every finished field, each field
starting at its own point so they don't grow in step; the Sabha's flag (`sabha-0` to `-2`)
waves; the barracks' pennant (`barracks-0` to `-3`) flutters; Vasuki's tail
(`rope-post-pull-1` to `-3`) ripples only while your own rope shift is running, with the live
worker count on the rope post's plaque; and a builder (`builder-raise`, `-swing`, `-strike`,
`-follow`) hammers a stone in front of any building whose timer is running, first build or
upgrade. The sea's waves drift too. The animations are client-only, and when the system asks
for reduced motion the map shows ripe crops, still flags, a lifted (still) tail and a builder
with the mallet raised instead. Still unused: the shore altar with its ward broken, and
walking and strike poses for every fighter. To change an animation's timing, edit its
durations in `animation.ts`; to change how it looks, change the drawings and export again.

## How timers work

Nothing ticks on the server. A building stores `upgradeFinishesAt`, and each resource stores
an amount, a rate per hour and the time it was last settled (`asOf`). On every read and
every command, the server settles the camp: it applies every build that finished before now,
in order, accruing resources at the rate in force between them. So a field that finished an
hour ago has produced exactly one hour of grain, whether the player looked once or a hundred
times.

The browser counts down from the server's finish times. For a player with the live socket open,
the server reads the camp itself when a timer runs out and pushes it (see The live socket); without
the socket the browser asks again when a timer runs out. It never decides an outcome.

## The live socket

The server pushes what it has decided instead of being polled. `/api/ws` is a STOMP-over-WebSocket
endpoint (Spring's in-memory broker); commands still go over REST.

- **Sign-in:** the handshake needs no token (browsers can't send headers on it, and a token in the
  address would end up in logs). The STOMP `CONNECT` frame carries `Authorization: Bearer <token>`,
  checked like a REST call. Without a valid one the server answers with an `ERROR` frame and closes
  the socket.
- **Following:** a player may subscribe only to their own queues, `/user/queue/<name>`. Sending over
  the socket is refused.
- **Who may connect:** only pages from `game.live.allowed-origins` (`GAME_ORIGIN`; Vite's
  `http://localhost:5173` by default, `https://<CHURN_DOMAIN>` in production).
- **Limits:** heartbeats every 10 s both ways, 64 KB per message, at most 3 tabs per player (the
  oldest closes with code 4409). A socket closes with code 4401 when its sign-in token runs out.

What the server pushes:

| Queue | Shape | When |
|-------|-------|------|
| `/user/queue/raid` | `GET /api/raids/current` | Every 200 ms while a raid runs (`LiveRaidFrames`). Running raids are kept in memory and stepped forward, finish on time with no tab open, and are picked up again after a restart. |
| `/user/queue/churn` | `GET /api/churn` (the meter with the camp) | When something is due: a build or training batch, a shift ending, the meter reaching a treasure (`LivePlayerClock`). Also on the next second after any of the player's commands, and at least once a minute. |
| `/user/queue/rival` | `GET /api/rival` | With the above, and at the rival's next turn. |
| `/user/queue/chapter` | `GET /api/chapter` | With the above, and when the treasure window or hold ends or the rival's next raid is due. |

The browser (`web/src/live/connection.ts`) keeps one socket per tab and reconnects after 1 s, 2 s,
4 s and so on up to 30 s. After each connect every screen reads its state once over REST, then
follows the pushes. While the socket is away for more than 5 s the old polling switches back on and
a small "Reconnecting…" note shows beside the camp title.

A rival raid's replay comes in one answer, `GET /api/defenses/{id}/replay/frames` (a frame per
second of battle), and plays back in the browser.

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
{ "type": "TRAIN_UNITS", "payload": { "unitType": "GUARDIAN", "count": 5 } }
{ "type": "CANCEL_TRAINING", "payload": { "batchId": "t3" } }
```

Refusal codes: `OUT_OF_BOUNDS`, `OVERLAPS`, `LIMIT_REACHED`, `BUILDER_BUSY`,
`ALREADY_UPGRADING`, `MAX_LEVEL`, `CAPPED_BY_SABHA`, `NOT_ENOUGH_RESOURCES`, `UNKNOWN_BUILDING`,
and for training `NO_BARRACKS`, `UNIT_LOCKED`, `BAD_COUNT`, `ARMY_FULL`, `QUEUE_FULL`, `UNKNOWN_BATCH`.

`/api/state` includes `camp.army`: trained units, the training queue, army space and queue slots.
`/api/catalog` includes `training`: unit costs, training times and stats, and what each barracks
level adds.

## The base camp today

- Map of 24 by 16 tiles, with the Sabha in the middle at level 1.
- Six buildings: Sabha, fields, timber yard, barracks, wall segments and rope post, each with
  three levels. The Sabha caps every other building's level and sets storage.
- Two resources, grain and timber, starting at 500 each.
- One builder: one building under construction at a time.
- Costs and timers live in `rules/src/main/java/com/churnofages/rules/catalog/BuildingCatalog.java`.
  They're starting values to tune in playtests.
- Art is Pattachitra-inspired drawings for every building, troop and the champion (see Art).

## Barracks training

- Two deva units: **guardians** (40 grain, 20 seconds each) and **sky archers** (60 grain and
  20 timber, 30 seconds each, unlocked at barracks level 2).
- The camp has one training queue. Batches train one after another, and the units in a batch
  join the army one at a time, so the first guardian of ten arrives after 20 seconds.
- Each finished barracks adds army space (20, 35 or 50 by level) and queue slots (3, 4 or 5).
  Trained units and units still in the queue both take space.
- You pay for a whole batch when you queue it. Cancelling a batch gives back the full cost of
  its untrained units, and the batches behind it move up.
- Training carries on while a barracks is being upgraded.
- Like build timers, nothing ticks: each batch stores when it starts and finishes, and settling
  the camp delivers every unit that finished by then.
- Numbers live in `rules/src/main/java/com/churnofages/rules/catalog/UnitCatalog.java`, as
  starting values to tune in playtests. Hitpoints, damage and range are for raids, which come later.

## The rope post and the churn meter

One shared meter, from 0 to 100%, runs the whole campaign. Both sides move it by stationing
workers at their rope post, and treasures rise at set points on it. In this first chapter the
meter stops at 15%, where Kamadhenu rises.

- **Shifts:** pick how many workers to send (a level 1 rope post holds 3, level 2 holds 5,
  level 3 holds 8). Each worker eats 30 grain for a two-hour shift, paid when it starts, and
  adds 0.5% to the meter an hour. You can call them home early; the grain isn't refunded.
- **Pull share:** the server counts each side's pull since the last treasure. When a treasure
  rises, the side that pulled more gets the first raid window on it (raids come later).
- **The asura side:** the computer-run rival (below) pulls the asura side with the same rules
  (`ChurnRules.apply` with `StartShift(ASURA, n)` and its own camp). Asura workers pull harder
  (0.65% an hour each); their venom fatigue comes later.
- Like build timers, nothing ticks. The meter stores where it was and the shifts pulling it,
  and the server works out where it is on every read: shifts that ended, treasures that rose,
  and the meter stopping, each at the exact moment it happened.
- The rules are in `rules/src/main/java/com/churnofages/rules/churn/`, with the numbers in
  `ChurnCatalog.java`. The meter is stored in the `campaigns` collection, one per player.

| Call | What it does |
|------|--------------|
| `GET /api/churn` | The meter and the player's camp, both settled to now. |
| `POST /api/churn/commands` | `{ "type": "START_SHIFT", "payload": { "workers": 3 } }` or `{ "type": "RECALL_WORKERS" }`. Returns the same shape, or `409` with a reason code. |

Refusal codes: `NO_ROPE_POST`, `BAD_WORKER_COUNT`, `SHIFT_RUNNING`, `NO_SHIFT`, `METER_AT_LIMIT`,
`NOT_ENOUGH_GRAIN`, `WRONG_SIDE`.

## The asura rival

Every player has a computer-run asura rival with a base camp of its own. It plays on the
server's clock with the same rules as the player: it places and raises buildings, trains asura
troops (Danava warriors, and Daitya slingers from a level 2 barracks), and sends workers to its
rope post, so the shared meter moves for both sides.

- **Nothing ticks here either.** The rival stores when its next turn is due. Whenever the
  player's meter or rival is read, the server first runs every turn the rival was due since
  then, in order, each at its own moment. A long absence is capped at a set number of turns,
  spread across the gap, so a returning player isn't met by an impossible camp.
- **How it decides**, each turn: send workers to the rope (enough to keep pace with the
  player's workers, fewer when it is well ahead), then the next step of its build order, then
  train troops with what's left, keeping grain back for the next building. Each move goes
  through `Rules.apply` / `ChurnRules.apply`; a move the rules refuse is skipped.
- **Deterministic.** Turn timing and building spots come from a seed stored with the rival, so
  the same seed and the same clock give the same rival. Tests fix the seed.
- **Difficulty** is `NORMAL` by default; set `RIVAL_DIFFICULTY` to `EASY`, `NORMAL` or `HARD`.
- **All of its numbers are placeholders** to tune by playing: turn spacing, the build order,
  how much it spends on troops, how hard it matches your pull, and the asura unit stats. They
  are in `rules/src/main/java/com/churnofages/rules/rival/RivalPacing.java` and
  `catalog/UnitCatalog.java`.
- The rules are in `rules/src/main/java/com/churnofages/rules/rival/`. The rival is stored
  inside the player's campaign document (`campaigns`), next to the meter, so a turn's camp and
  rope changes are saved together. Its camp is an ordinary camp with buildings and troops, ready
  for raids to target.
- A camp can only train its own side's troops (`WRONG_FACTION`).

| Call | What it does |
|------|--------------|
| `GET /api/rival` | The rival's camp level, buildings, army, its pull on the meter next to the player's, and its latest moves, settled to now. |

The web app shows this in a separate "Asura rival" panel beside the camp; the map is unchanged.

## Player settings

A player's own choices about how the game looks, saved on their account in the
`player_settings` collection so they follow the player to any computer.

| Call | What it does |
|------|--------------|
| `GET /api/settings` | `{ "artStyle": "pattachitra" }`. A player who never chose gets Pattachitra. |
| `PUT /api/settings` | `{ "artStyle": "warli" }` saves the art style (`pattachitra`, `warli`, `gond`, `mysore`, `comic` or `thangka`; the last two show as "coming soon" in the picker until their art is in) and returns it. Anything else is a `400`. |

The user menu shows an Art style section once more than one style is ready
(`web/src/game/artStyles.ts`). Picking a style redraws the camp map at once; a raid under way
keeps its look until it ends.

## Raids

From the rival panel, pick how many trained guardians and sky archers to take and start a
live raid on the asura rival's camp. The raid screen shows its camp in the same 2.5D view.

- **Playing it.** Pick a troop card and click the shaded band along the map's edge to land a
  few at a time. Land the champion, Vira, the same way. While Vira is on the field, aim the
  Agneyastra once anywhere on the map: it burns every asura and building in a circle. Troops
  fight on their own. End raid calls them home early.
- **The server runs the battle.** A raid stores its seed, both sides as they were at the start,
  and every input with the battle tick it landed on. Any request replays those inputs from the
  seed up to now, so the battle moves on the server's clock and a reload or a second tab sees
  the same fight. The rules are plain Java in `rules/src/main/java/com/churnofages/rules/raid/`
  (`Battle` steps the fight, `RaidRules` checks the start and replays).
- **It ends** when every building falls, every deva who landed has fallen, time runs out, or
  you end it. It counts as a victory if the Sabha falls or at least half the camp is destroyed
  (walls don't count toward the share).
- **Results.** Loot is a share of the rival's stored grain and timber, scaled by how much was
  destroyed, and capped by your storage. Your fallen troops leave your army and its fallen
  defenders leave its army. Loot and losses are applied once, when the raid is saved as
  finished. The rival's buildings stand again after the raid.
- **The browser polls** the raid four times a second while it runs; the design doc's WebSocket
  stream can replace the polling later without changing the server's battle.
- **All of the numbers are placeholders** to tune by playing: the 3-minute timer, drops of 3,
  the 2-tile drop band, sight and reach, Vira's stats, the Agneyastra's radius and damage,
  building hitpoints, the 40% loot share and the 50% victory line. They are in
  `rules/src/main/java/com/churnofages/rules/raid/RaidSettings.java`.

| Call | What it does |
|------|--------------|
| `GET /api/raids/current` | The running raid, stepped to now, or a finished one you haven't left yet. `raid` is null when there is none. |
| `POST /api/raids` | Start a raid: `{"units": {"GUARDIAN": 10, "SKY_ARCHER": 4}}`. Add `"target": "ALTAR"` to raid the shore altar while you hold its raid window (the default is `"CAMP"`). |
| `POST /api/raids/current/inputs` | `{"kind": "DROP_TROOPS", "unit": "GUARDIAN", "count": 3, "x": 0.5, "y": 6}`, `DROP_CHAMPION` and `FIRE_ASTRA` with `x` and `y`, or `RETREAT`. |
| `POST /api/raids/current/dismiss` | Leave a finished raid's results. |

Refusal codes (`409`): `RAID_UNDER_WAY`, `NO_RAID`, `RAID_OVER`, `NO_TROOPS`, `BAD_COUNT`,
`NOT_ENOUGH_TROOPS`, `WRONG_SIDE`, `NONE_LEFT`, `OUTSIDE_DROP_ZONE`, `OUT_OF_BOUNDS`,
`CHAMPION_ALREADY_DROPPED`, `CHAMPION_NOT_ON_FIELD`, `ASTRA_USED`, `ALTAR_CLOSED`.

## Kamadhenu

The first chapter ends with Kamadhenu, the wish-granting cow, rising from the ocean.

- **She rises** when the churn meter reaches 15%. The side pulling harder at that moment gets
  the first 15-minute raid window at the shore altar (a tie goes to you).
- **The shore altar** is a raid of its own: the altar and half of the rival's army guarding it.
  Break the altar's ward and Kamadhenu is yours. If your window ends without a win, the rival
  takes her. If the rival gets the window, it takes her when she rises.
- **Taking her back.** While the rival holds her, winning a raid on its camp brings her home.
- **Holding her.** While you hold Kamadhenu your grain comes in 25% faster. The rival raids
  your camp 5 minutes after you claim her, then every 10 minutes when its army is at least
  1.2 times yours. If a rival raid beats your camp, it takes her back.
- **Replays.** The server plays out each rival raid from its seed. The camp screen tells you
  when one happened and lets you watch it.
- **Finishing the chapter.** Hold her for 30 minutes in a row and chapter one is won. Rival
  raids stop, and you keep the grain bonus.
- **A simplification:** a rival raid is played out when you next load the game, against your
  camp as it stands then, and is recorded at the time it was due.
- **All of the numbers are placeholders:** 15%, the 15-minute window, half the army, the 30-minute
  hold, +25% grain, the 5 and 10 minute raid gaps, the 1.2 margin and the altar's 1200
  hitpoints. They are in `rules/src/main/java/com/churnofages/rules/chapter/ChapterSettings.java`,
  `Treasure.java` and `raid/RaidSettings.java`.

| Call | What it does |
|------|--------------|
| `GET /api/chapter` | The chapter's state: `status` (`NOT_RISEN`, `AT_ALTAR`, `HELD_BY_YOU`, `HELD_BY_RIVAL`, `WON`), who holds the raid window and until when, the altar's guards, when you started holding her, the next rival raid, and recent rival raids on your camp. |
| `GET /api/defenses/{id}/replay?tick=N` | A rival raid on your camp, played out to tick `N` (10 ticks a second). |
| `POST /api/defenses/{id}/seen` | Mark a rival raid as seen, so the camp screen stops showing it. |

## Still to do for the first chapter

From the design doc's first playable version:

- WebSocket push for finished timers and raid warnings, and the persisted event log
