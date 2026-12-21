package com.churnofages.rules;

import com.churnofages.rules.RuleViolation.Reason;
import com.churnofages.rules.catalog.BuildingCatalog;
import com.churnofages.rules.catalog.UnitCatalog;
import com.churnofages.rules.command.TrainUnits;
import com.churnofages.rules.model.Army;
import com.churnofages.rules.model.Building;
import com.churnofages.rules.model.BuildingType;
import com.churnofages.rules.model.Camp;
import com.churnofages.rules.model.Faction;
import com.churnofages.rules.model.Resource;
import com.churnofages.rules.model.ResourceStock;
import com.churnofages.rules.model.UnitType;
import com.churnofages.rules.raid.Battle;
import com.churnofages.rules.raid.RaidInput.DropTroops;
import com.churnofages.rules.raid.RaidRules;
import com.churnofages.rules.raid.RaidSettings;
import com.churnofages.rules.raid.RaidSetup;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The siege workshop and the Gaja ram: building them, and what they do in a raid. */
class SiegeTest {

    private static final Instant T0 = Instant.parse("2026-12-21T00:00:00Z");

    private final Rules rules = new Rules(BuildingCatalog.standard(), UnitCatalog.standard());
    private final RaidRules raids = new RaidRules(rules, RaidSettings.standard());

    /** A deva camp with a level 3 Sabha, a level 1 barracks and, if asked, a finished siege workshop. */
    private Camp camp(boolean workshop) {
        Camp camp = rules.newCamp(Faction.DEVA, T0);
        Building sabha = camp.sabha();
        List<Building> buildings = new ArrayList<>();
        buildings.add(new Building(sabha.id(), sabha.type(), sabha.x(), sabha.y(), 3, null));
        buildings.add(new Building("b2", BuildingType.BARRACKS, 2, 2, 1, null));
        if (workshop) {
            buildings.add(new Building("b3", BuildingType.SIEGE_WORKSHOP, 2, 8, 1, null));
        }
        Map<Resource, ResourceStock> stores = new EnumMap<>(Resource.class);
        for (Resource r : Resource.values()) {
            stores.put(r, new ResourceStock(5_000, 0, T0));
        }
        return camp.withBuildings(buildings).withResources(stores).withNextBuildingNumber(4);
    }

    @Test
    void theWorkshopNeedsALevelThreeSabha() {
        assertEquals(List.of(0, 0, 1), rules.catalog().spec(BuildingType.SIEGE_WORKSHOP).maxCountBySabhaLevel());
    }

    @Test
    void ramsNeedAFinishedWorkshop() {
        RuleViolation v = assertThrows(RuleViolation.class,
                () -> rules.apply(camp(false), new TrainUnits(UnitType.GAJA_RAM, 1), T0));
        assertEquals(Reason.NO_WORKSHOP, v.reason());
    }

    @Test
    void theWorkshopBuildsRamsInItsOwnQueueUpToItsCap() {
        Camp camp = rules.apply(camp(true), new TrainUnits(UnitType.GAJA_RAM, 2), T0).camp();
        TrainingStatus status = rules.trainingStatus(camp);
        assertEquals(1, status.siegeLevel());
        assertEquals(2, status.siegeUsed());
        assertEquals(1, status.siegeQueued());
        assertEquals(0, status.queueUsed(), "the barracks queue stays free");
        assertEquals(8, status.armyUsed(), "each ram takes four army spaces");
        assertEquals(5_000 - 300, camp.stock(Resource.GRAIN).amount());
        // Guardians train beside the rams.
        Camp both = rules.apply(camp, new TrainUnits(UnitType.GUARDIAN, 2), T0).camp();
        assertEquals(T0, both.army().queue().getLast().startsAt());
        RuleViolation full = assertThrows(RuleViolation.class,
                () -> rules.apply(camp, new TrainUnits(UnitType.GAJA_RAM, 1), T0));
        assertEquals(Reason.WORKSHOP_FULL, full.reason());
        Camp built = rules.settle(camp, T0.plusSeconds(180)).camp();
        assertEquals(2, built.army().count(UnitType.GAJA_RAM));
    }

    /** An asura camp with a single wall standing well clear of the Sabha. */
    private Camp asuraCampWithAWall() {
        Camp camp = rules.newCamp(Faction.ASURA, T0);
        List<Building> buildings = new ArrayList<>(camp.buildings());
        buildings.add(new Building("w1", BuildingType.WALL, 3, 5, 1, null));
        return camp.withBuildings(buildings).withArmy(Army.EMPTY);
    }

    private double wallHp(Battle battle) {
        return battle.structures().stream().filter(s -> s.id().equals("w1")).findFirst().orElseThrow().hp();
    }

    private Battle dropNextToTheWall(UnitType unit) {
        Battle battle = raids.start(new RaidSetup(7, asuraCampWithAWall(), Map.of(unit, 1)));
        battle.apply(new DropTroops(0, unit, 1, 0.5, 8.5));
        for (int i = 0; i < 100; i++) {
            battle.step();
        }
        return battle;
    }

    @Test
    void aRamGoesForTheNearestWallAndBreaksIt() {
        Battle ram = dropNextToTheWall(UnitType.GAJA_RAM);
        assertTrue(wallHp(ram) <= 0, "300 hp at 80 a second against walls falls inside ten seconds");
    }

    @Test
    void aGuardianWalksPastAWallThatIsntInItsWay() {
        Battle guardian = dropNextToTheWall(UnitType.GUARDIAN);
        assertEquals(300, wallHp(guardian), 1e-9);
    }

    @Test
    void ramsAreSiegeUnitsThatHitBuildingsFourTimesAsHard() {
        RaidSettings s = RaidSettings.standard();
        assertTrue(s.isSiege(UnitType.GAJA_RAM));
        assertFalse(s.isSiege(UnitType.GUARDIAN));
        assertEquals(4.0, s.structureMultiplier(UnitType.GAJA_RAM), 1e-9);
        assertEquals(1.0, s.structureMultiplier(UnitType.GUARDIAN), 1e-9);
    }
}
