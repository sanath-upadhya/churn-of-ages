package com.churnofages.rules.raid;

import com.churnofages.rules.Rules;
import com.churnofages.rules.catalog.BuildingCatalog;
import com.churnofages.rules.model.Army;
import com.churnofages.rules.model.Camp;
import com.churnofages.rules.model.Faction;
import com.churnofages.rules.model.Resource;
import com.churnofages.rules.model.ResourceStock;
import com.churnofages.rules.model.UnitType;
import com.churnofages.rules.raid.RaidInput.DropChampion;
import com.churnofages.rules.raid.RaidInput.FireAstra;
import com.churnofages.rules.raid.RaidInput.Retreat;
import com.churnofages.rules.raid.RaidViolation.Reason;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.EnumMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** From chapter five, tapas buys the champion extra astra blasts in a raid. */
class AstraPowerTest {

    private static final Instant T0 = Instant.parse("2026-12-21T00:00:00Z");

    private final Rules rules = new Rules(BuildingCatalog.standard());
    private final RaidRules raids = new RaidRules(rules, RaidSettings.standard());

    @Test
    void tapasBuysUpToTwoExtraBlastsAtEightyEach() {
        assertEquals(AstraPower.ONE.blasts(), AstraPower.forTapas(79).blasts());
        assertEquals(2, AstraPower.forTapas(80).blasts());
        assertEquals(3, AstraPower.forTapas(160).blasts());
        assertEquals(3, AstraPower.forTapas(10_000).blasts(), "three blasts at most");
        assertEquals(0, AstraPower.forTapas(500).tapasFor(1), "the first blast is free");
        assertEquals(160, AstraPower.forTapas(500).tapasFor(3));
        assertEquals(300, AstraPower.forTapas(500).rechargeTicks(), "30 seconds at 100 ms a step");
    }

    @Test
    void aCampsTapasSetsItsBlasts() {
        Camp camp = withTapas(rules.newCamp(Faction.DEVA, T0), 170);
        assertEquals(3, raids.astraPower(camp).blasts());
        assertEquals(1, raids.astraPower(withTapas(camp, 20)).blasts());
    }

    @Test
    void eachBlastAfterTheFirstWaitsForTheRechargeAndThereAreNoMoreThanAllowed() {
        Battle battle = raids.start(new RaidSetup(7, rules.newCamp(Faction.ASURA, T0), Map.of(UnitType.GUARDIAN, 1),
                0, false, new AstraPower(3, 100, 80)));
        battle.apply(new DropChampion(0, 0.5, 8));
        battle.apply(new FireAstra(0, 2, 2));
        assertEquals(2, battle.astrasLeft());
        assertEquals(100L, battle.astraReadyAtTick());
        battle.runTo(50);
        assertEquals(Reason.ASTRA_RECHARGING, assertThrows(RaidViolation.class,
                () -> battle.apply(new FireAstra(50, 2, 2))).reason());
        battle.runTo(100);
        battle.apply(new FireAstra(100, 2, 2));
        battle.runTo(200);
        battle.apply(new FireAstra(200, 2, 2));
        assertEquals(3, battle.astraBlasts().size());
        assertEquals(0, battle.astrasLeft());
        assertNull(battle.astraReadyAtTick());
        assertEquals(Reason.ASTRA_USED, assertThrows(RaidViolation.class,
                () -> battle.apply(new FireAstra(900, 2, 2))).reason());
        battle.apply(new Retreat(200));
        assertEquals(160, battle.result().astraTapas());
    }

    @Test
    void theRaiderPaysForExtraBlastsWhenTheRaidEnds() {
        Camp raider = withTapas(rules.newCamp(Faction.DEVA, T0).withArmy(Army.EMPTY.withUnits(Map.of(UnitType.GUARDIAN, 1))), 200);
        Battle battle = raids.start(new RaidSetup(7, rules.newCamp(Faction.ASURA, T0), Map.of(UnitType.GUARDIAN, 1),
                0, false, raids.astraPower(raider)));
        battle.apply(new DropChampion(0, 0.5, 8));
        battle.apply(new FireAstra(0, 2, 2));
        battle.runTo(300);
        battle.apply(new FireAstra(300, 2, 2));
        battle.apply(new Retreat(300));
        Camp after = raids.applyToRaider(raider, battle.result(), T0);
        assertEquals(120, after.stock(Resource.TAPAS).amount(), 1e-9);
    }

    @Test
    void beforeChapterFiveTheAstraStillFiresOnceAndCostsNothing() {
        Battle battle = raids.start(new RaidSetup(7, rules.newCamp(Faction.ASURA, T0), Map.of(UnitType.GUARDIAN, 1)));
        battle.apply(new DropChampion(0, 0.5, 8));
        battle.apply(new FireAstra(0, 12, 8));
        assertEquals(Reason.ASTRA_USED, assertThrows(RaidViolation.class,
                () -> battle.apply(new FireAstra(5_000, 12, 8))).reason());
        battle.apply(new Retreat(1));
        assertEquals(0, battle.result().astraTapas());
    }

    private static Camp withTapas(Camp camp, double tapas) {
        Map<Resource, ResourceStock> resources = new EnumMap<>(camp.resources());
        resources.put(Resource.TAPAS, new ResourceStock(tapas, 0, T0));
        return camp.withResources(resources);
    }
}
