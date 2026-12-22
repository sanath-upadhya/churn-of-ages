package com.churnofages.rules.raid;

import com.churnofages.rules.catalog.BuildingSpec;
import com.churnofages.rules.catalog.UnitCatalog;
import com.churnofages.rules.catalog.UnitSpec;
import com.churnofages.rules.churn.Treasure;
import com.churnofages.rules.model.Building;
import com.churnofages.rules.model.BuildingType;
import com.churnofages.rules.model.Camp;
import com.churnofages.rules.model.Faction;
import com.churnofages.rules.model.Resource;
import com.churnofages.rules.model.ResourceStock;
import com.churnofages.rules.model.Tile;
import com.churnofages.rules.model.UnitType;
import com.churnofages.rules.raid.RaidInput.DropChampion;
import com.churnofages.rules.raid.RaidInput.DropTroops;
import com.churnofages.rules.raid.RaidInput.FireAstra;
import com.churnofages.rules.raid.RaidInput.Retreat;
import com.churnofages.rules.raid.RaidViolation.Reason;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SplittableRandom;
import java.util.function.Function;

/**
 * One live raid, stepped forward a tick at a time. It is the only mutable thing in the rules:
 * stepping a battle thousands of times through immutable copies would be slow, and a battle
 * never outlives the request that replays it. Build one with {@link RaidRules#start} or
 * {@link RaidRules#replay}.
 *
 * <p>Everything here is deterministic. The seed only places the defenders; after that the same
 * inputs at the same ticks always give the same battle, so a raid can be replayed from its seed
 * and inputs.
 *
 * <p>How fighters behave, kept simple for the first playable version:
 * <ul>
 *   <li>Raiders fight a defender within sight; otherwise they head for the nearest standing
 *       building that isn't a wall, and attack it once in reach.</li>
 *   <li>A building in the way stops them. They break through walls, and step round other
 *       buildings where they can, breaking through only if they can't.</li>
 *   <li>Defenders wait at their post by the barracks, leave it for a raider within sight, and
 *       go back when no raider is near.</li>
 *   <li>Riders (Gandharva riders, night raiders) ride past defenders, fighting only one that
 *       is already within reach, and head for fields and timber yards first. Their first blow
 *       after a run of a few tiles is a charge that lands several seconds of damage at once.</li>
 *   <li>Siege units (the Gaja ram, the Ashma yantra) never fight troops, and don't defend. They go for the nearest standing wall
 *       within a few tiles, else the nearest building, and hit walls and buildings several times
 *       as hard as their usual damage. Defenders fight them like any raider.</li>
 *   <li>Buildings don't fight back yet; defensive buildings come later.</li>
 *   <li>On the horse's map the shore dais can't be harmed: raiders go for the snare stakes, and
 *       the raid is won only when every snare is cut.</li>
 *   <li>A raider holding the seven-headed horse moves faster, troops and champion alike, by the
 *       setup's speed bonus.</li>
 * </ul>
 */
public final class Battle {

    public enum Side { RAIDER, DEFENDER }

    public enum EndReason { TIME_UP, RETREAT, ALL_DESTROYED, RAIDERS_GONE }

    public enum ChampionState { READY, ON_FIELD, FALLEN }

    /** The champion's fighter id. */
    public static final String CHAMPION_ID = "champion";

    /** The fighter id of the asura champion guarding his camp. */
    public static final String GUARD_CHAMPION_ID = "guard-champion";

    private static final double EPSILON = 1e-9;

    private final RaidSettings settings;
    /** The forge's bonus a level; the same for every camp. */
    private static final com.churnofages.rules.catalog.ForgeCatalog FORGE = com.churnofages.rules.catalog.ForgeCatalog.standard();
    private final RaidSetup setup;
    private final int mapWidth;
    private final int mapHeight;
    private final List<Fighter> fighters = new ArrayList<>();
    private final List<Structure> structures = new ArrayList<>();
    private final Map<UnitType, Integer> remaining = new EnumMap<>(UnitType.class);
    private final Map<UnitType, Integer> raiderLosses = new EnumMap<>(UnitType.class);
    private final Map<UnitType, Integer> defenderLosses = new EnumMap<>(UnitType.class);
    private final long grainAtStart;
    private final long timberAtStart;
    private final long tapasAtStart;
    private final long oreAtStart;
    private final Faction raiderFaction;
    /** Deva raiders always bring Vira; asura raiders bring Durjaya from chapter three on. */
    private final boolean hasChampion;
    private final UnitCatalog unitCatalog;
    /** The raider's speed, as a multiple of the usual: above 1 while they hold the horse. */
    private final double raiderSpeed;
    /** The horse's map: snare stakes round the dais, won only when every snare is cut. */
    private final boolean snareMap;
    /** The Kalpavriksha's map: won by breaking the altar's ward, while fire braziers heal the guards. */
    private final boolean kalpaMap;

    /**
     * How many hitpoints a second each of the guards gets back while any asura fire brazier still
     * burns on the Kalpavriksha's raid map. A placeholder, like the other raid numbers.
     */
    public static final double BRAZIER_HEAL_PER_SECOND = 8;
    /** Tiles of the defender's camp under Halahala: troops on them lose hitpoints every step. */
    private final Set<Tile> poisoned;

    private long tick;
    private long nextRaiderNumber = 1;
    private ChampionState championState = ChampionState.READY;
    private final List<AstraBlast> astraBlasts = new ArrayList<>();
    private boolean anyDropped;
    private RaidResult result;

    Battle(RaidSettings settings, RaidSetup setup, Function<BuildingType, BuildingSpec> buildingSpecs,
           UnitCatalog units) {
        this.settings = settings;
        this.setup = setup;
        Camp defender = setup.defender();
        this.mapWidth = defender.mapWidth();
        this.mapHeight = defender.mapHeight();
        this.raiderFaction = defender.faction() == Faction.DEVA ? Faction.ASURA : Faction.DEVA;
        this.hasChampion = raiderFaction == Faction.DEVA || setup.asuraChampion();
        this.grainAtStart = (long) Math.floor(defender.stock(Resource.GRAIN).amount());
        this.timberAtStart = (long) Math.floor(defender.stock(Resource.TIMBER).amount());
        ResourceStock tapas = defender.stock(Resource.TAPAS);
        this.tapasAtStart = tapas == null ? 0 : (long) Math.floor(tapas.amount());
        ResourceStock ore = defender.stock(Resource.ORE);
        this.oreAtStart = ore == null ? 0 : (long) Math.floor(ore.amount());
        this.unitCatalog = units;
        this.raiderSpeed = 1 + setup.raiderSpeedPercent() / 100.0;
        this.snareMap = defender.buildings().stream().anyMatch(b -> b.type() == BuildingType.SNARE
                || b.type() == BuildingType.SEAL_STONE);
        this.kalpaMap = defender.buildings().stream().anyMatch(b -> b.type() == BuildingType.KALPA_ALTAR);
        this.poisoned = defender.poisoned() == null ? Set.of() : Set.copyOf(defender.poisoned());
        int wallBonusPercent = 0;
        for (com.churnofages.rules.churn.Treasure t : defender.treasures()) {
            wallBonusPercent += t.wallBonusPercent();
        }

        for (Building b : defender.buildings()) {
            BuildingSpec spec = buildingSpecs.apply(b.type());
            double hp = settings.hitpoints(b.type(), b.level());
            if (b.type() == BuildingType.WALL) {
                // Airavata's blessing: the holder's walls stand stronger.
                hp *= 1 + wallBonusPercent / 100.0;
            }
            structures.add(new Structure(b.id(), b.type(), b.x(), b.y(), spec.width(), spec.height(), b.level(), hp));
        }
        for (UnitType type : UnitType.values()) {
            if (type.faction() == raiderFaction) {
                remaining.put(type, setup.brought(type));
            }
        }
        placeDefenders(defender, new SplittableRandom(setup.seed()));
        if (setup.asuraChampion() && defender.faction() == Faction.ASURA) {
            placeGuardChampion(new SplittableRandom(setup.seed() ^ 0x5DEECE66DL));
        }
    }

    // ---------------------------------------------------------------- reading

    public long tick() {
        return tick;
    }

    public boolean ended() {
        return result != null;
    }

    /** How the raid ended, or null while it is still going. */
    public RaidResult result() {
        return result;
    }

    public RaidSettings settings() {
        return settings;
    }

    public RaidSetup setup() {
        return setup;
    }

    public int mapWidth() {
        return mapWidth;
    }

    public int mapHeight() {
        return mapHeight;
    }

    /** Troops still waiting to be dropped, by type. */
    public Map<UnitType, Integer> remaining() {
        return Map.copyOf(remaining);
    }

    public ChampionState championState() {
        return championState;
    }

    /** Whether the raiders have a champion to drop at all. Asura raiders have one from chapter three on. */
    public boolean hasChampion() {
        return hasChampion;
    }

    /** The raiding side. */
    public Faction raiderFaction() {
        return raiderFaction;
    }

    /** The raiders' champion, whether or not they have one in this raid. */
    public RaidSettings.ChampionSpec champion() {
        return settings.champion(raiderFaction);
    }

    /** The raiders' champion's astra. */
    public RaidSettings.AstraSpec astra() {
        return settings.astra(raiderFaction);
    }

    /** Where and when the astra was last fired, or null if it hasn't been. */
    public AstraBlast astraBlast() {
        return astraBlasts.isEmpty() ? null : astraBlasts.getLast();
    }

    /** Every astra blast so far, oldest first. */
    public List<AstraBlast> astraBlasts() {
        return List.copyOf(astraBlasts);
    }

    /** Astra blasts the champion may still fire in this raid. */
    public int astrasLeft() {
        return Math.max(0, setup.astra().blasts() - astraBlasts.size());
    }

    /** The first tick the next blast may be fired, once it has recharged; null with none left. */
    public Long astraReadyAtTick() {
        if (astrasLeft() == 0) {
            return null;
        }
        AstraBlast last = astraBlast();
        return last == null ? 0L : last.tick() + setup.astra().rechargeTicks();
    }

    /** Fighters still standing, raiders and defenders. */
    public List<FighterView> fighters() {
        return fighters.stream().filter(Fighter::alive).map(Fighter::view).toList();
    }

    /** Every building, standing or destroyed. */
    public List<StructureView> structures() {
        return structures.stream().map(Structure::view).toList();
    }

    public int destructionPercent() {
        int total = 0;
        int destroyed = 0;
        for (Structure s : structures) {
            if (!counts(s)) {
                continue;
            }
            total++;
            if (!s.standing()) {
                destroyed++;
            }
        }
        return total == 0 ? 0 : destroyed * 100 / total;
    }

    /**
     * Whether a building counts toward destruction and is something raiders head for: not walls,
     * which they only break when they're in the way, and not the shore dais or the gem's altar,
     * which can't be harmed.
     */
    private static boolean counts(Structure s) {
        return !walls(s.type) && !unharmed(s.type);
    }

    /** The shore dais and the gem's altar: what their snares or seals hold can't be harmed. */
    static boolean unharmed(BuildingType type) {
        return type == BuildingType.DAIS || type == BuildingType.GEM_ALTAR;
    }

    /** Walls and the stockade round Airavata's altar: they block the way, and siege units go for them. */
    static boolean walls(BuildingType type) {
        return type == BuildingType.WALL || ring(type);
    }

    /** The stakes and gate of Airavata's stockade, and the thorn hedge and gate round the tree. */
    private static boolean ring(BuildingType type) {
        return type == BuildingType.STOCKADE || type == BuildingType.STOCKADE_GATE
                || type == BuildingType.THORN_HEDGE || type == BuildingType.THORN_GATE;
    }

    public boolean sabhaDestroyed() {
        return structures.stream().anyMatch(s -> s.type == BuildingType.SABHA && !s.standing());
    }

    /** Grain taken so far: a share of the defender's stores that grows with destruction. */
    public long lootGrain() {
        return loot(grainAtStart);
    }

    public long lootTimber() {
        return loot(timberAtStart);
    }

    /** Tapas taken so far from the defender's ritual grounds, the same share as grain and timber. */
    public long lootTapas() {
        return loot(tapasAtStart);
    }

    /** Ore taken so far from the defender's stores, the same share as grain and timber. */
    public long lootOre() {
        return loot(oreAtStart);
    }

    private long loot(long stored) {
        return (long) Math.floor(stored * settings.lootShare() * lootMultiplier() * destructionPercent() / 100.0);
    }

    /** 1, plus each brought troop type's loot bonus weighted by its share of the troops brought. */
    private double lootMultiplier() {
        int brought = 0;
        double bonus = 0;
        for (Map.Entry<UnitType, Integer> e : setup.attackers().entrySet()) {
            brought += e.getValue();
            bonus += e.getValue() * settings.lootBonus().getOrDefault(e.getKey(), 0.0);
        }
        return brought == 0 ? 1 : 1 + bonus / brought;
    }

    /** True when a point is somewhere the raider may drop troops: near the map's edge, not on a building. */
    public boolean inDropZone(double x, double y) {
        if (!onMap(x, y)) {
            return false;
        }
        double d = settings.dropZoneDepth();
        boolean nearEdge = x < d || y < d || x > mapWidth - d || y > mapHeight - d;
        return nearEdge && structureAt(x, y) == null;
    }

    // ---------------------------------------------------------------- inputs

    /**
     * Applies an input at the battle's current tick.
     *
     * @throws RaidViolation if the raid is over or the input isn't allowed now
     */
    public void apply(RaidInput input) {
        if (ended()) {
            throw new RaidViolation(Reason.RAID_OVER, "The raid is over");
        }
        if (input.tick() != tick) {
            throw new IllegalArgumentException("Input for tick " + input.tick() + " applied at tick " + tick);
        }
        switch (input) {
            case DropTroops drop -> dropTroops(drop);
            case DropChampion drop -> dropChampion(drop);
            case FireAstra fire -> fireAstra(fire);
            case Retreat ignored -> finish(EndReason.RETREAT);
        }
        checkEnd();
    }

    private void dropTroops(DropTroops drop) {
        if (drop.unit().faction() != raiderFaction) {
            throw new RaidViolation(Reason.WRONG_SIDE, "You can't drop asura troops");
        }
        if (drop.count() < 1 || drop.count() > settings.maxDropPerInput()) {
            throw new RaidViolation(Reason.BAD_COUNT,
                    "Drop between 1 and " + settings.maxDropPerInput() + " troops at a time");
        }
        UnitSpec spec = unitCatalog.spec(drop.unit());
        int left = remaining.getOrDefault(drop.unit(), 0);
        if (left < drop.count()) {
            throw new RaidViolation(Reason.NONE_LEFT,
                    left == 0 ? "No " + spec.name().toLowerCase() + "s left to drop"
                            : "Only " + left + " " + spec.name().toLowerCase() + (left == 1 ? "" : "s") + " left to drop");
        }
        checkDropPoint(drop.x(), drop.y());
        for (int i = 0; i < drop.count(); i++) {
            double[] p = spread(drop.x(), drop.y(), i);
            fighters.add(Fighter.unit("r" + nextRaiderNumber++, Side.RAIDER, spec, p[0], p[1],
                    settings.speed().get(drop.unit()) * raiderSpeed, reach(spec.range()),
                    FORGE.percent(setup.raiderForge().weapons()), FORGE.percent(setup.raiderForge().armor())));
        }
        remaining.put(drop.unit(), left - drop.count());
        anyDropped = true;
    }

    private void dropChampion(DropChampion drop) {
        if (!hasChampion) {
            throw new RaidViolation(Reason.WRONG_SIDE, "These raiders have no champion");
        }
        if (championState != ChampionState.READY) {
            throw new RaidViolation(Reason.CHAMPION_ALREADY_DROPPED, "The champion is already in the raid");
        }
        checkDropPoint(drop.x(), drop.y());
        RaidSettings.ChampionSpec c = champion();
        fighters.add(new Fighter(CHAMPION_ID, Side.RAIDER, null, true, drop.x(), drop.y(), c.hitpoints(),
                c.damagePerSecond(), reach(c.range()), c.speed() * raiderSpeed));
        championState = ChampionState.ON_FIELD;
        anyDropped = true;
    }

    private void fireAstra(FireAstra fire) {
        if (astrasLeft() == 0) {
            int all = setup.astra().blasts();
            throw new RaidViolation(Reason.ASTRA_USED, all == 1 ? "The astra has already been fired this raid"
                    : "All " + all + " astra blasts have been fired this raid");
        }
        if (tick < astraReadyAtTick()) {
            throw new RaidViolation(Reason.ASTRA_RECHARGING, "The astra is still recharging");
        }
        if (championState != ChampionState.ON_FIELD) {
            throw new RaidViolation(Reason.CHAMPION_NOT_ON_FIELD, "Drop the champion first: the astra is theirs to fire");
        }
        if (!onMap(fire.x(), fire.y())) {
            throw new RaidViolation(Reason.OUT_OF_BOUNDS, "Aim the astra at the camp");
        }
        RaidSettings.AstraSpec astra = astra();
        double r = astra.radius();
        for (Fighter f : fighters) {
            if (f.alive() && f.side == Side.DEFENDER && distance(f.x, f.y, fire.x(), fire.y()) <= r + EPSILON) {
                hit(f, astra.unitDamage());
                if (f.alive() && astra.push() > 0) {
                    pushBack(f, fire.x(), fire.y(), astra.push());
                }
            }
        }
        for (Structure s : structures) {
            if (s.standing() && s.distanceTo(fire.x(), fire.y()) <= r + EPSILON) {
                hit(s, astra.buildingDamage());
            }
        }
        astraBlasts.add(new AstraBlast(tick, fire.x(), fire.y(), r));
    }

    /**
     * Throws a fighter {@code by} tiles straight away from where a blast struck. A fighter at the
     * blast's centre goes toward the map's left edge. It stops short of the map's edge and of
     * standing buildings.
     */
    private void pushBack(Fighter f, double fromX, double fromY, double by) {
        double dx = f.x - fromX;
        double dy = f.y - fromY;
        double len = Math.hypot(dx, dy);
        if (len < EPSILON) {
            dx = -1;
            dy = 0;
            len = 1;
        }
        double steps = 10;
        for (int i = 1; i <= steps; i++) {
            double nx = f.x + dx / len * by / steps;
            double ny = f.y + dy / len * by / steps;
            if (nx < 0.05 || ny < 0.05 || nx > mapWidth - 0.05 || ny > mapHeight - 0.05 || structureAt(nx, ny) != null) {
                break;
            }
            f.moveTo(nx, ny);
        }
    }

    private void checkDropPoint(double x, double y) {
        if (!inDropZone(x, y)) {
            throw new RaidViolation(Reason.OUTSIDE_DROP_ZONE, "Drop troops near the edge of the camp, off the buildings");
        }
    }

    /** Where the i-th troop of one drop lands: a small fixed cluster round the point, kept in the drop zone. */
    private double[] spread(double x, double y, int i) {
        double[][] offsets = {{0, 0}, {0.35, 0.2}, {-0.2, 0.35}, {0.2, -0.35}, {-0.35, -0.2}};
        double[] o = offsets[i % offsets.length];
        double px = x + o[0];
        double py = y + o[1];
        return inDropZone(px, py) ? new double[]{px, py} : new double[]{x, y};
    }

    // ---------------------------------------------------------------- stepping

    /** Steps the battle forward until it reaches {@code target}, or ends first. */
    public void runTo(long target) {
        while (!ended() && tick < target) {
            step();
        }
    }

    /** Moves the battle forward one tick. */
    public void step() {
        if (ended()) {
            return;
        }
        tick++;
        double dt = settings.tickSeconds();
        // A plain index loop: nothing is added while stepping, and fallen fighters stay in the list.
        for (int i = 0; i < fighters.size(); i++) {
            Fighter f = fighters.get(i);
            if (!f.alive()) {
                continue;
            }
            if (f.side == Side.RAIDER) {
                actRaider(f, dt);
            } else {
                actDefender(f, dt);
            }
        }
        poison(dt);
        heal(dt);
        checkEnd();
    }

    /** While any asura fire brazier still burns, every guard still standing heals. */
    private void heal(double dt) {
        if (!kalpaMap || structures.stream().noneMatch(s -> s.type == BuildingType.FIRE_BRAZIER && s.standing())) {
            return;
        }
        double amount = BRAZIER_HEAL_PER_SECOND * dt;
        for (int i = 0; i < fighters.size(); i++) {
            Fighter f = fighters.get(i);
            if (f.alive() && f.side == Side.DEFENDER && f.hp < f.maxHp) {
                f.hp = Math.min(f.maxHp, f.hp + amount);
            }
        }
    }

    /** Whether any asura fire brazier still burns. */
    public boolean braziersBurning() {
        return structures.stream().anyMatch(s -> s.type == BuildingType.FIRE_BRAZIER && s.standing());
    }

    /** On the Kalpavriksha's map: whether the altar's ward is broken. */
    private boolean altarBroken() {
        return structures.stream().anyMatch(s -> s.type == BuildingType.KALPA_ALTAR && !s.standing());
    }

    /** Every troop, on either side, standing on a poisoned tile loses hitpoints. */
    private void poison(double dt) {
        if (poisoned.isEmpty()) {
            return;
        }
        double damage = settings.poisonDamagePerSecond() * dt;
        for (int i = 0; i < fighters.size(); i++) {
            Fighter f = fighters.get(i);
            if (f.alive() && onPoison(f.x, f.y)) {
                hit(f, damage);
            }
        }
    }

    /** Whether the tile under this point is poisoned. */
    public boolean onPoison(double x, double y) {
        return poisoned.contains(new Tile((int) Math.floor(x), (int) Math.floor(y)));
    }

    /** The defender's tiles under Halahala, sorted by row then column. */
    public List<Tile> poisoned() {
        return poisoned.stream().sorted(java.util.Comparator.comparingInt(Tile::y).thenComparingInt(Tile::x)).toList();
    }

    private void actRaider(Fighter f, double dt) {
        if (!f.champion && settings.isSiege(f.unit)) {
            actSiege(f, dt);
            return;
        }
        boolean rider = !f.champion && settings.isRider(f.unit);
        Fighter enemy = nearestFighter(Side.DEFENDER, f.x, f.y, rider ? f.reach : settings.attackerSight());
        if (enemy != null) {
            engageFighter(f, enemy, dt);
            return;
        }
        Structure target = f.target;
        if (target == null || !target.standing()) {
            target = rider ? nearestStore(f.x, f.y) : nearestStructure(f.x, f.y);
            f.target = target;
        }
        if (target == null) {
            return;
        }
        if (target.distanceTo(f.x, f.y) <= f.reach + EPSILON) {
            hit(target, blow(f, dt));
            return;
        }
        double[] goal = target.closestPoint(f.x, f.y);
        moveToward(f, goal[0], goal[1], dt, target);
    }

    /**
     * A siege unit ignores troops: it goes for the nearest standing wall within its sight, else the
     * nearest building, and keeps at it until it falls.
     */
    private void actSiege(Fighter f, double dt) {
        Structure target = f.target;
        if (target == null || !target.standing()) {
            // A stone-thrower looks a little past its own throw, so walls in reach come first.
            Structure wall = nearestWall(f.x, f.y, Math.max(settings.siegeSight(), f.reach + 2));
            target = wall != null ? wall : nearestStructure(f.x, f.y);
            f.target = target;
        }
        if (target == null) {
            return;
        }
        if (target.distanceTo(f.x, f.y) <= f.reach + EPSILON) {
            hit(target, blow(f, dt) * settings.structureMultiplier(f.unit));
            return;
        }
        double[] goal = target.closestPoint(f.x, f.y);
        moveToward(f, goal[0], goal[1], dt, target);
    }

    /** The nearest standing wall within {@code within} tiles, or null. */
    private Structure nearestWall(double x, double y, double within) {
        Structure best = null;
        double bestDistance = within + EPSILON;
        for (Structure s : structures) {
            if (!s.standing() || !walls(s.type)) {
                continue;
            }
            double d = s.distanceTo(x, y);
            if (d < bestDistance) {
                best = s;
                bestDistance = d;
            }
        }
        return best;
    }

    private void actDefender(Fighter f, double dt) {
        Fighter enemy = nearestFighter(Side.RAIDER, f.x, f.y, settings.defenderSight());
        if (enemy != null) {
            engageFighter(f, enemy, dt);
        } else if (distance(f.x, f.y, f.homeX, f.homeY) > 0.1) {
            moveToward(f, f.homeX, f.homeY, dt, null);
        }
    }

    private void engageFighter(Fighter f, Fighter enemy, double dt) {
        if (distance(f.x, f.y, enemy.x, enemy.y) <= f.reach + EPSILON) {
            hit(enemy, blow(f, dt));
        } else {
            moveToward(f, enemy.x, enemy.y, dt, null);
        }
    }

    /**
     * Steps a fighter toward a point. A building in the way blocks the step: the fighter slides
     * along it if it can; a raider that can't, or that walked into a wall, attacks what blocks it.
     */
    private void moveToward(Fighter f, double gx, double gy, double dt, Structure goal) {
        double dx = gx - f.x;
        double dy = gy - f.y;
        double dist = Math.hypot(dx, dy);
        if (dist < EPSILON) {
            return;
        }
        double step = Math.min(dist, f.speed * dt);
        double nx = f.x + dx / dist * step;
        double ny = f.y + dy / dist * step;
        Structure blocker = blockerAt(nx, ny, goal);
        if (blocker == null) {
            f.run(nx, ny);
            return;
        }
        if (f.side == Side.RAIDER && blocker != OFF_MAP && walls(blocker.type)) {
            hit(blocker, f.dps * dt * settings.structureMultiplier(f.unit));
            return;
        }
        // Slide along the building: try the larger of the two moves on its own first. When the
        // goal sits straight behind the building, the sideways move heads for the nearer corner,
        // so the fighter walks round it instead of rocking back and forth against it.
        boolean alongX = Math.abs(dx) >= Math.abs(dy);
        double sideX = Math.signum(dx);
        double sideY = Math.signum(dy);
        if (blocker != OFF_MAP) {
            if (alongX && gy >= blocker.y && gy <= blocker.y + blocker.h) {
                sideY = (f.y - blocker.y) < (blocker.y + blocker.h - f.y) ? -1 : 1;
            } else if (!alongX && gx >= blocker.x && gx <= blocker.x + blocker.w) {
                sideX = (f.x - blocker.x) < (blocker.x + blocker.w - f.x) ? -1 : 1;
            }
        }
        double sx = f.x + sideX * step;
        double sy = f.y + sideY * step;
        double[][] tries = alongX
                ? new double[][]{{sx, f.y}, {f.x, sy}}
                : new double[][]{{f.x, sy}, {sx, f.y}};
        for (double[] t : tries) {
            if (Math.abs(t[0] - f.x) + Math.abs(t[1] - f.y) > EPSILON && blockerAt(t[0], t[1], goal) == null) {
                f.run(t[0], t[1]);
                return;
            }
        }
        if (f.side == Side.RAIDER) {
            hit(blocker, f.dps * dt * settings.structureMultiplier(f.unit));
        }
    }

    /** A standing building other than {@code goal} covering the point, or off the map counts as blocked (null structure but blocked). */
    private Structure blockerAt(double x, double y, Structure goal) {
        if (!onMap(x, y)) {
            return OFF_MAP;
        }
        Structure s = structureAt(x, y);
        return s == goal ? null : s;
    }

    private Structure structureAt(double x, double y) {
        for (Structure s : structures) {
            if (s.standing() && s.contains(x, y)) {
                return s;
            }
        }
        return null;
    }

    private Fighter nearestFighter(Side side, double x, double y, double within) {
        Fighter best = null;
        double bestDistance = within + EPSILON;
        for (Fighter f : fighters) {
            if (!f.alive() || f.side != side) {
                continue;
            }
            double d = distance(x, y, f.x, f.y);
            if (d < bestDistance) {
                best = f;
                bestDistance = d;
            }
        }
        return best;
    }

    /**
     * The damage a fighter deals this step. A rider's first blow after running far enough is a
     * charge: several seconds of its damage at once. Any blow ends the run.
     */
    private double blow(Fighter f, double dt) {
        double damage = f.dps * dt;
        if (!f.champion && settings.isRider(f.unit) && f.ran >= settings.chargeDistance() - EPSILON) {
            damage = f.dps * settings.chargeBlowSeconds();
        }
        f.ran = 0;
        return damage;
    }

    /** The nearest standing field or timber yard, or else the nearest standing building that isn't a wall. */
    private Structure nearestStore(double x, double y) {
        Structure best = null;
        double bestDistance = Double.MAX_VALUE;
        for (Structure s : structures) {
            if (!s.standing() || (s.type != BuildingType.FIELDS && s.type != BuildingType.TIMBER_YARD)) {
                continue;
            }
            double d = s.distanceTo(x, y);
            if (d < bestDistance) {
                best = s;
                bestDistance = d;
            }
        }
        return best != null ? best : nearestStructure(x, y);
    }

    private Structure nearestStructure(double x, double y) {
        Structure best = null;
        double bestDistance = Double.MAX_VALUE;
        for (Structure s : structures) {
            if (!s.standing() || !counts(s)) {
                continue;
            }
            double d = s.distanceTo(x, y);
            if (d < bestDistance) {
                best = s;
                bestDistance = d;
            }
        }
        return best;
    }

    private void hit(Fighter f, double damage) {
        f.hp -= damage;
        if (f.hp <= EPSILON) {
            f.hp = 0;
            if (f.champion) {
                if (f.side == Side.RAIDER) {
                    championState = ChampionState.FALLEN;
                }
            } else {
                Map<UnitType, Integer> losses = f.side == Side.RAIDER ? raiderLosses : defenderLosses;
                losses.merge(f.unit, 1, Integer::sum);
            }
        }
    }

    private void hit(Structure s, double damage) {
        if (s == OFF_MAP || unharmed(s.type)) {
            return;
        }
        s.hp = Math.max(0, s.hp - damage);
        if (s.hp <= EPSILON) {
            s.hp = 0;
        }
    }

    private void checkEnd() {
        if (ended()) {
            return;
        }
        if (structures.stream().noneMatch(s -> s.standing() && counts(s)) || (kalpaMap && altarBroken())) {
            finish(EndReason.ALL_DESTROYED);
        } else if (anyDropped && nothingLeftToFight()) {
            finish(EndReason.RAIDERS_GONE);
        } else if (tick >= settings.durationTicks()) {
            finish(EndReason.TIME_UP);
        }
    }

    private boolean nothingLeftToFight() {
        boolean raiderStanding = fighters.stream().anyMatch(f -> f.alive() && f.side == Side.RAIDER);
        boolean troopsLeft = remaining.values().stream().anyMatch(n -> n > 0);
        boolean championLeft = hasChampion && championState == ChampionState.READY;
        return !raiderStanding && !troopsLeft && !championLeft;
    }

    private void finish(EndReason reason) {
        int percent = destructionPercent();
        boolean sabha = sabhaDestroyed();
        // On the horse's map only cutting every snare frees the horse; on the gem's, breaking every seal.
        // On the Kalpavriksha's map only breaking the altar's ward wins; the braziers only feed the guards.
        boolean victory = snareMap ? percent >= 100 : kalpaMap ? altarBroken()
                : sabha || percent >= settings.victoryPercent();
        result = new RaidResult(reason, tick, percent, sabha, victory,
                lootGrain(), lootTimber(), lootTapas(), raiderLosses, defenderLosses, championState == ChampionState.FALLEN,
                structures.stream().filter(s -> s.type == BuildingType.WALL && !s.standing()).map(s -> s.id).toList(),
                setup.astra().tapasFor(astraBlasts.size()),
                setup.raiderTree() ? TreeReturn.of(raiderLosses) : Map.of(),
                setup.defender().holds(Treasure.PARIJATA) ? TreeReturn.of(defenderLosses) : Map.of(),
                lootOre());
    }

    // ---------------------------------------------------------------- setup

    /**
     * Puts the defender's trained troops round their barracks (or the Sabha if there is none,
     * or the shore dais or altar on a treasure raid), at spots picked from the seed.
     */
    private void placeDefenders(Camp defender, SplittableRandom random) {
        Structure post = structures.stream().filter(s -> s.type == BuildingType.BARRACKS).findFirst()
                .or(() -> structures.stream().filter(s -> s.type == BuildingType.SABHA).findFirst())
                .or(() -> structures.stream().filter(s -> unharmed(s.type)).findFirst())
                .orElseGet(() -> structures.stream()
                        .filter(s -> s.type == BuildingType.ALTAR || s.type == BuildingType.TREE_ALTAR
                                || s.type == BuildingType.KALPA_ALTAR || s.type == BuildingType.AMRITA_ALTAR)
                        .findFirst().orElse(null));
        if (post == null) {
            return;
        }
        int number = 1;
        for (UnitType type : UnitType.values()) {
            if (type.faction() != defender.faction()) {
                continue;
            }
            if (settings.isSiege(type)) {
                // Siege units stay in their workshop: they can't fight troops.
                continue;
            }
            UnitSpec spec = unitCatalog.spec(type);
            for (int i = 0; i < defender.army().count(type); i++) {
                double[] spot = defenderSpot(post, random);
                Fighter f = Fighter.unit("d" + number++, Side.DEFENDER, spec, spot[0], spot[1],
                        settings.speed().get(type), reach(spec.range()),
                        FORGE.percent(defender.army().forge().weapons()), FORGE.percent(defender.army().forge().armor()));
                fighters.add(f);
            }
        }
    }

    /** Durjaya waits by the asura Sabha when the devas raid its camp. */
    private void placeGuardChampion(SplittableRandom random) {
        // He guards the asura Sabha, or on the finale's raid map the amrita's altar.
        Structure sabha = structures.stream().filter(s -> s.type == BuildingType.SABHA).findFirst()
                .or(() -> structures.stream().filter(s -> s.type == BuildingType.AMRITA_ALTAR).findFirst())
                .orElse(null);
        if (sabha == null) {
            return;
        }
        RaidSettings.ChampionSpec c = settings.champion(Faction.ASURA);
        double[] spot = defenderSpot(sabha, random);
        fighters.add(new Fighter(GUARD_CHAMPION_ID, Side.DEFENDER, null, true, spot[0], spot[1], c.hitpoints(),
                c.damagePerSecond(), reach(c.range()), c.speed()));
    }

    private double[] defenderSpot(Structure post, SplittableRandom random) {
        double cx = post.x + post.w / 2.0;
        double cy = post.y + post.h / 2.0;
        for (int attempt = 0; attempt < 12; attempt++) {
            double angle = random.nextDouble() * Math.PI * 2;
            double ring = Math.max(post.w, post.h) / 2.0 + 0.6 + random.nextDouble() * 1.4;
            double x = cx + Math.cos(angle) * ring;
            double y = cy + Math.sin(angle) * ring;
            if (onMap(x, y) && structureAt(x, y) == null && insideStockade(x, y)) {
                return new double[]{x, y};
            }
        }
        // Crowded: stand just off the post's front corner.
        return new double[]{Math.min(mapWidth - 0.5, post.x + post.w + 0.3), Math.min(mapHeight - 0.5, post.y + post.h + 0.3)};
    }

    /** True where there is no stockade, or strictly inside it: the altar's guards wait inside. */
    private boolean insideStockade(double x, double y) {
        int x0 = Integer.MAX_VALUE;
        int y0 = Integer.MAX_VALUE;
        int x1 = Integer.MIN_VALUE;
        int y1 = Integer.MIN_VALUE;
        for (Structure s : structures) {
            if (ring(s.type)) {
                x0 = Math.min(x0, s.x);
                y0 = Math.min(y0, s.y);
                x1 = Math.max(x1, s.x);
                y1 = Math.max(y1, s.y);
            }
        }
        return x0 == Integer.MAX_VALUE || (x > x0 + 1 && x < x1 && y > y0 + 1 && y < y1);
    }

    private double reach(int range) {
        return range <= 1 ? settings.meleeReach() : range;
    }

    private boolean onMap(double x, double y) {
        return x >= 0 && y >= 0 && x <= mapWidth && y <= mapHeight;
    }

    private static double distance(double x1, double y1, double x2, double y2) {
        return Math.hypot(x1 - x2, y1 - y2);
    }

    // ---------------------------------------------------------------- state

    /** Stands for the map's edge when a step would leave the map. */
    private static final Structure OFF_MAP = new Structure("edge", BuildingType.WALL, -1, -1, 0, 0, 0, 0);

    private static final class Fighter {
        final String id;
        final Side side;
        final UnitType unit;
        final boolean champion;
        final double maxHp;
        final double dps;
        final double reach;
        final double speed;
        final double homeX;
        final double homeY;
        double x;
        double y;
        double hp;
        /** Tiles run since this fighter last struck: a rider's charge needs a run. */
        double ran;
        Structure target;

        Fighter(String id, Side side, UnitType unit, boolean champion, double x, double y, double hp, double dps,
                double reach, double speed) {
            this.id = id;
            this.side = side;
            this.unit = unit;
            this.champion = champion;
            this.x = x;
            this.y = y;
            this.homeX = x;
            this.homeY = y;
            this.hp = hp;
            this.maxHp = hp;
            this.dps = dps;
            this.reach = reach;
            this.speed = speed;
        }

        static Fighter unit(String id, Side side, UnitSpec spec, double x, double y, double speed, double reach) {
            return unit(id, side, spec, x, y, speed, reach, 0, 0);
        }

        /** A troop with the forge's bonuses: {@code damagePercent} more damage, {@code hpPercent} more hit points. */
        static Fighter unit(String id, Side side, UnitSpec spec, double x, double y, double speed, double reach,
                            int damagePercent, int hpPercent) {
            return new Fighter(id, side, spec.type(), false, x, y, spec.hitpoints() * (100 + hpPercent) / 100.0,
                    spec.damagePerSecond() * (100 + damagePercent) / 100.0, reach, speed);
        }

        boolean alive() {
            return hp > 0;
        }

        void moveTo(double nx, double ny) {
            x = nx;
            y = ny;
        }

        /** Moves under its own power, counting the run toward a charge. */
        void run(double nx, double ny) {
            ran += Math.hypot(nx - x, ny - y);
            moveTo(nx, ny);
        }

        FighterView view() {
            return new FighterView(id, side, unit, champion, x, y, hp, maxHp);
        }
    }

    private static final class Structure {
        final String id;
        final BuildingType type;
        final int x;
        final int y;
        final int w;
        final int h;
        final int level;
        final double maxHp;
        double hp;

        Structure(String id, BuildingType type, int x, int y, int w, int h, int level, double hp) {
            this.id = id;
            this.type = type;
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
            this.level = level;
            this.hp = hp;
            this.maxHp = hp;
        }

        boolean standing() {
            return hp > 0;
        }

        boolean contains(double px, double py) {
            if (walls(type)) {
                // Wall tiles join edge to edge: each one owns its near edges, so no one slips
                // through the seam between two tiles of a run.
                return px >= x && px < x + w && py >= y && py < y + h;
            }
            return px > x && px < x + w && py > y && py < y + h;
        }

        double[] closestPoint(double px, double py) {
            return new double[]{Math.clamp(px, x, x + w), Math.clamp(py, y, y + h)};
        }

        double distanceTo(double px, double py) {
            double[] c = closestPoint(px, py);
            return Math.hypot(px - c[0], py - c[1]);
        }

        StructureView view() {
            return new StructureView(id, type, x, y, w, h, level, hp, maxHp);
        }
    }

    /** A fighter as it stands now. {@code unit} is null for the champion. */
    public record FighterView(String id, Side side, UnitType unit, boolean champion, double x, double y, double hp,
                              double maxHp) {
    }

    /** A building in the battle; destroyed when {@code hp} is 0. */
    public record StructureView(String id, BuildingType type, int x, int y, int width, int height, int level,
                                double hp, double maxHp) {
        public boolean destroyed() {
            return hp <= 0;
        }
    }

    /** The astra's blast: when, where and how wide. */
    public record AstraBlast(long tick, double x, double y, double radius) {
    }
}
