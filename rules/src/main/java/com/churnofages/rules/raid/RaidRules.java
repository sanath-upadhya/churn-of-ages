package com.churnofages.rules.raid;

import com.churnofages.rules.Rules;
import com.churnofages.rules.churn.Treasure;
import com.churnofages.rules.model.Army;
import com.churnofages.rules.model.BuildingType;
import com.churnofages.rules.model.Camp;
import com.churnofages.rules.model.Resource;
import com.churnofages.rules.model.ResourceStock;
import com.churnofages.rules.model.UnitType;
import com.churnofages.rules.raid.RaidViolation.Reason;

import java.time.Duration;
import java.time.Instant;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Raids: starting one, replaying it from its seed and inputs, and what it changes in both
 * camps once it ends.
 *
 * <p>Troops stay in the raider's army while a raid runs; only the ones that fall are taken away
 * when it ends. That keeps a raid a single change to each camp, made once, at the end.
 */
public final class RaidRules {

    private final Rules rules;
    private final RaidSettings settings;

    public RaidRules(Rules rules, RaidSettings settings) {
        this.rules = rules;
        this.settings = settings;
    }

    public RaidSettings settings() {
        return settings;
    }

    /**
     * Checks that a raider may bring these troops, before a raid starts.
     *
     * @throws RaidViolation if they brought none, brought the other side's troops, or more than they have
     */
    public void checkStart(Camp raider, Map<UnitType, Integer> troops) {
        int total = 0;
        for (Map.Entry<UnitType, Integer> e : troops.entrySet()) {
            int count = e.getValue() == null ? 0 : e.getValue();
            if (count < 0) {
                throw new RaidViolation(Reason.BAD_COUNT, "Troop counts can't be negative");
            }
            if (count == 0) {
                continue;
            }
            if (e.getKey().faction() != raider.faction()) {
                throw new RaidViolation(Reason.WRONG_SIDE, "Your camp can't bring "
                        + rules.unitCatalog().spec(e.getKey()).name().toLowerCase() + "s");
            }
            int have = raider.army().count(e.getKey());
            if (count > have) {
                throw new RaidViolation(Reason.NOT_ENOUGH_TROOPS, "You have " + have + " "
                        + rules.unitCatalog().spec(e.getKey()).name().toLowerCase() + (have == 1 ? "" : "s") + " trained");
            }
            total += count;
        }
        if (total == 0) {
            throw new RaidViolation(Reason.NO_TROOPS, "Pick at least one trained troop to raid with");
        }
    }

    /**
     * How much faster than usual this camp's troops and champion move when it raids, in percent:
     * the sum of the raid speed bonuses of the treasures it holds.
     */
    public int speedPercent(Camp raider) {
        return raider.treasures().stream().mapToInt(t -> t.raidSpeedPercent()).sum();
    }

    /**
     * The astra blasts this camp's champion may fire in a raid from chapter five on: the free one,
     * and as many extra ones as its tapas pays for.
     */
    public AstraPower astraPower(Camp raider) {
        ResourceStock tapas = raider.stock(Resource.TAPAS);
        return AstraPower.forTapas(tapas == null ? 0 : (long) Math.floor(tapas.amount()),
                raider.holds(Treasure.KAUSTUBHA));
    }

    /** A new battle at tick 0. */
    public Battle start(RaidSetup setup) {
        return new Battle(settings, setup, rules.catalog()::spec, rules.unitCatalog());
    }

    /**
     * Rebuilds a battle from its setup and inputs, then steps it to {@code nowTick}. Inputs must
     * be in tick order. An input recorded after the battle ended is ignored.
     */
    public Battle replay(RaidSetup setup, List<RaidInput> inputs, long nowTick) {
        Battle battle = start(setup);
        for (RaidInput input : inputs) {
            battle.runTo(input.tick());
            if (battle.ended()) {
                break;
            }
            battle.apply(input);
        }
        battle.runTo(nowTick);
        return battle;
    }

    /** The tick a raid that started at {@code startedAt} has reached at {@code now}, capped at the raid's length. */
    public long tickAt(Instant startedAt, Instant now) {
        long millis = Math.max(0, Duration.between(startedAt, now).toMillis());
        return Math.min(settings.durationTicks(), millis / settings.tickMillis());
    }

    /** When a raid that started at {@code startedAt} runs out of time. */
    public Instant endsAt(Instant startedAt) {
        return startedAt.plusMillis(settings.durationTicks() * settings.tickMillis());
    }

    /**
     * The raider's camp after a raid: fallen troops gone, loot added up to the storage cap, and
     * any extra astra blasts paid for in tapas (never below zero).
     * {@code raider} should already be settled to the moment the raid ended.
     */
    public Camp applyToRaider(Camp raider, RaidResult result, Instant now) {
        Army army = raider.army().withUnits(subtract(raider.army().units(),
                TreeReturn.gone(result.attackerLosses(), result.attackerReturned())));
        Map<Resource, ResourceStock> resources = new EnumMap<>(raider.resources());
        add(resources, Resource.GRAIN, result.lootGrain(), rules.storageCap(raider, Resource.GRAIN), now);
        add(resources, Resource.TIMBER, result.lootTimber(), rules.storageCap(raider, Resource.TIMBER), now);
        add(resources, Resource.TAPAS, result.lootTapas(), rules.storageCap(raider, Resource.TAPAS), now);
        add(resources, Resource.ORE, result.lootOre(), rules.storageCap(raider, Resource.ORE), now);
        take(resources, Resource.TAPAS, result.astraTapas(), now);
        return raider.withArmy(army).withResources(resources);
    }

    /**
     * The defender's camp after a raid: fallen troops gone, loot taken from the stores (never
     * below zero). Buildings aren't damaged for good: they are back up after the raid, as in
     * most games of this kind. Walls are the exception: a wall broken in the raid is gone until
     * its owner lays it again, so stone-throwers and rams leave real gaps.
     */
    public Camp applyToDefender(Camp defender, RaidResult result, Instant now) {
        Army army = defender.army().withUnits(subtract(defender.army().units(),
                TreeReturn.gone(result.defenderLosses(), result.defenderReturned())));
        Map<Resource, ResourceStock> resources = new EnumMap<>(defender.resources());
        take(resources, Resource.GRAIN, result.lootGrain(), now);
        take(resources, Resource.TIMBER, result.lootTimber(), now);
        take(resources, Resource.TAPAS, result.lootTapas(), now);
        take(resources, Resource.ORE, result.lootOre(), now);
        // Broken walls stay broken: they leave the camp until its owner lays them again.
        java.util.Set<String> broken = java.util.Set.copyOf(result.wallsBroken());
        Camp camp = defender.withArmy(army).withResources(resources);
        if (!broken.isEmpty()) {
            camp = camp.withBuildings(camp.buildings().stream()
                    .filter(b -> !(b.type() == BuildingType.WALL && broken.contains(b.id())))
                    .toList());
        }
        return camp;
    }

    private static Map<UnitType, Integer> subtract(Map<UnitType, Integer> units, Map<UnitType, Integer> losses) {
        Map<UnitType, Integer> left = new EnumMap<>(UnitType.class);
        units.forEach((type, n) -> left.put(type, Math.max(0, n - losses.getOrDefault(type, 0))));
        return left;
    }

    private static void add(Map<Resource, ResourceStock> resources, Resource r, long amount, long cap, Instant now) {
        ResourceStock s = resources.get(r);
        if (s == null || amount <= 0) {
            return;
        }
        double next = Math.max(s.amount(), Math.min(cap, s.amount() + amount));
        resources.put(r, new ResourceStock(next, s.ratePerHour(), now));
    }

    private static void take(Map<Resource, ResourceStock> resources, Resource r, long amount, Instant now) {
        ResourceStock s = resources.get(r);
        if (s == null || amount <= 0) {
            return;
        }
        resources.put(r, new ResourceStock(Math.max(0, s.amount() - amount), s.ratePerHour(), now));
    }
}
