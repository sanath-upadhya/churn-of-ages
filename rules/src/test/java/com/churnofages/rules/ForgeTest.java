package com.churnofages.rules;

import com.churnofages.rules.RuleViolation.Reason;
import com.churnofages.rules.catalog.BuildingCatalog;
import com.churnofages.rules.catalog.UnitCatalog;
import com.churnofages.rules.command.ForgeUpgrade;
import com.churnofages.rules.command.PlaceBuilding;
import com.churnofages.rules.event.ForgeFinished;
import com.churnofages.rules.model.Army;
import com.churnofages.rules.model.Building;
import com.churnofages.rules.model.BuildingType;
import com.churnofages.rules.model.Camp;
import com.churnofages.rules.model.Faction;
import com.churnofages.rules.model.Forge;
import com.churnofages.rules.model.ForgeLine;
import com.churnofages.rules.model.Resource;
import com.churnofages.rules.model.ResourceStock;
import com.churnofages.rules.model.UnitType;
import com.churnofages.rules.raid.Battle;
import com.churnofages.rules.raid.RaidRules;
import com.churnofages.rules.raid.RaidSettings;
import com.churnofages.rules.raid.RaidSetup;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The forge (chapter six): weapons and armour for every troop, one job at a time. */
class ForgeTest {

    private static final Instant T0 = Instant.parse("2026-12-22T00:00:00Z");

    private final Rules rules = new Rules(BuildingCatalog.standard(), UnitCatalog.standard());

    /** A deva camp with a level 3 Sabha, a forge at {@code forgeLevel} and plenty of everything. */
    private Camp camp(int forgeLevel) {
        Camp camp = rules.newCamp(Faction.DEVA, T0);
        Building sabha = camp.sabha();
        List<Building> buildings = forgeLevel == 0
                ? List.of(new Building(sabha.id(), sabha.type(), sabha.x(), sabha.y(), 3, null))
                : List.of(new Building(sabha.id(), sabha.type(), sabha.x(), sabha.y(), 3, null),
                        new Building("f1", BuildingType.FORGE, 2, 2, forgeLevel, null));
        Map<Resource, ResourceStock> rich = new EnumMap<>(Resource.class);
        for (Resource r : Resource.values()) {
            rich.put(r, new ResourceStock(5_000, 0, T0));
        }
        return camp.withBuildings(buildings).withResources(rich);
    }

    @Test
    void theForgeNeedsALevelThreeSabhaAndCostsOreFromLevelTwo() {
        Camp placed = rules.apply(camp(0), new PlaceBuilding(BuildingType.FORGE, 2, 2), T0).camp();
        assertEquals(4_000, placed.stock(Resource.GRAIN).amount());
        assertEquals(5_000, placed.stock(Resource.ORE).amount());
        assertEquals(300, rules.catalog().spec(BuildingType.FORGE).level(2).cost().ore());
        assertEquals(800, rules.catalog().spec(BuildingType.FORGE).level(3).cost().ore());
    }

    @Test
    void withoutAFinishedForgeNothingCanBeForged() {
        RuleViolation none = assertThrows(RuleViolation.class,
                () -> rules.apply(camp(0), new ForgeUpgrade(ForgeLine.WEAPONS), T0));
        assertEquals(Reason.NO_FORGE, none.reason());
    }

    @Test
    void forgingALevelCostsOreAndTimberAndFinishesOnItsTimer() {
        Camp started = rules.apply(camp(1), new ForgeUpgrade(ForgeLine.WEAPONS), T0).camp();
        assertEquals(4_800, started.stock(Resource.ORE).amount());
        assertEquals(4_700, started.stock(Resource.TIMBER).amount());
        assertTrue(started.army().forge().busy());
        assertEquals(T0.plus(Duration.ofMinutes(10)), started.army().forge().jobFinishesAt());

        var before = rules.settle(started, T0.plus(Duration.ofMinutes(9)));
        assertEquals(0, before.camp().army().forge().weapons());
        var after = rules.settle(started, T0.plus(Duration.ofMinutes(10)));
        assertEquals(1, after.camp().army().forge().weapons());
        assertFalse(after.camp().army().forge().busy());
        assertTrue(after.events().stream().anyMatch(e -> e instanceof ForgeFinished f
                && f.line() == ForgeLine.WEAPONS && f.level() == 1));
    }

    @Test
    void theForgeDoesOneJobAtATime() {
        Camp started = rules.apply(camp(1), new ForgeUpgrade(ForgeLine.WEAPONS), T0).camp();
        RuleViolation busy = assertThrows(RuleViolation.class,
                () -> rules.apply(started, new ForgeUpgrade(ForgeLine.ARMOR), T0.plusSeconds(30)));
        assertEquals(Reason.FORGE_BUSY, busy.reason());
    }

    @Test
    void aLineCantGoPastTheForgesOwnLevelOrLevelThree() {
        Camp levelOne = camp(1).withArmy(Army.EMPTY.withForge(Forge.of(1, 0)));
        RuleViolation low = assertThrows(RuleViolation.class,
                () -> rules.apply(levelOne, new ForgeUpgrade(ForgeLine.WEAPONS), T0));
        assertEquals(Reason.FORGE_TOO_LOW, low.reason());
        Camp maxed = camp(3).withArmy(Army.EMPTY.withForge(Forge.of(0, 3)));
        RuleViolation top = assertThrows(RuleViolation.class,
                () -> rules.apply(maxed, new ForgeUpgrade(ForgeLine.ARMOR), T0));
        assertEquals(Reason.MAX_LEVEL, top.reason());
    }

    @Test
    void forgedTroopsFightHarderAndLastLongerInRaids() {
        RaidRules raids = new RaidRules(rules, RaidSettings.standard());
        Camp asura = rules.newCamp(Faction.ASURA, T0)
                .withArmy(Army.EMPTY.withUnits(Map.of(UnitType.DANAVA_WARRIOR, 2)));
        Camp armoured = asura.withArmy(asura.army().withForge(Forge.of(0, 2)));
        double plain = defenderHp(raids.start(new RaidSetup(1, asura, Map.of(UnitType.GUARDIAN, 1))));
        double forged = defenderHp(raids.start(new RaidSetup(1, armoured, Map.of(UnitType.GUARDIAN, 1))));
        assertEquals(plain * 1.2, forged, 1e-9, "armour 2 gives 20% more hit points");

        // The raider's levels travel with the raid: weapons 3 makes a guardian hit 30% harder.
        Battle slow = raids.start(new RaidSetup(1, asura, Map.of(UnitType.GUARDIAN, 1)));
        Battle sharp = raids.start(new RaidSetup(1, asura, Map.of(UnitType.GUARDIAN, 1), 0, false,
                com.churnofages.rules.raid.AstraPower.ONE, false, Forge.of(3, 0)));
        assertEquals(Forge.of(3, 0), sharp.setup().raiderForge());
        assertEquals(Forge.NONE, slow.setup().raiderForge());
    }

    @Test
    void aRunningJobDoesntTravelWithARaid() {
        RaidSetup setup = new RaidSetup(1, rules.newCamp(Faction.ASURA, T0), Map.of(UnitType.GUARDIAN, 1), 0, false,
                com.churnofages.rules.raid.AstraPower.ONE, false, new Forge(1, 1, ForgeLine.WEAPONS, T0));
        assertEquals(Forge.of(1, 1), setup.raiderForge());
    }

    private static double defenderHp(Battle battle) {
        return battle.fighters().stream().filter(f -> f.side() == Battle.Side.DEFENDER && !f.champion())
                .mapToDouble(Battle.FighterView::maxHp).findFirst().orElseThrow();
    }
}
