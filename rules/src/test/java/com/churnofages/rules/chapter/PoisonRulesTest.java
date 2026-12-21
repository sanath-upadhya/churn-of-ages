package com.churnofages.rules.chapter;

import com.churnofages.rules.Rules;
import com.churnofages.rules.RuleViolation;
import com.churnofages.rules.catalog.BuildingCatalog;
import com.churnofages.rules.command.PlaceBuilding;
import com.churnofages.rules.model.Building;
import com.churnofages.rules.model.BuildingType;
import com.churnofages.rules.model.Camp;
import com.churnofages.rules.model.Faction;
import com.churnofages.rules.model.Resource;
import com.churnofages.rules.model.Tile;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PoisonRulesTest {

    private static final Instant ROSE = Instant.parse("2026-12-21T10:00:00Z");
    private static final long SEED = 42;

    private final Rules rules = new Rules(BuildingCatalog.standard());
    private final PoisonRules poison = new PoisonRules(PoisonSettings.standard());
    private final Camp player = rules.newCamp(Faction.DEVA, ROSE);
    private final Camp rival = rules.newCamp(Faction.ASURA, ROSE);

    @Test
    void itRisesOnSixTilesAlongEachCampsShoreEdge() {
        Poison p = poison.rise(ROSE, player, rival);
        assertEquals(6, p.playerTiles().size());
        assertEquals(6, p.rivalTiles().size());
        assertTrue(p.playerTiles().stream().allMatch(t -> t.x() == 0));
        assertEquals(List.of(new Tile(0, 5), new Tile(0, 6), new Tile(0, 7), new Tile(0, 8), new Tile(0, 9), new Tile(0, 10)),
                p.playerTiles());
        assertEquals(ROSE.plus(Duration.ofMinutes(4)), p.nextSpreadAt());
        assertEquals(0, p.offered());
        assertFalse(p.contained());
    }

    @Test
    void everyFourMinutesItSpreadsOneTileNextToItInEachCamp() {
        Poison risen = poison.rise(ROSE, player, rival);
        PoisonRules.Spread none = poison.spread(risen, player, rival, SEED, ROSE.plus(Duration.ofMinutes(3)));
        assertTrue(none.steps().isEmpty());
        assertEquals(risen, none.poison());

        PoisonRules.Spread three = poison.spread(risen, player, rival, SEED, ROSE.plus(Duration.ofMinutes(12)));
        assertEquals(3, three.steps().size());
        assertEquals(ROSE.plus(Duration.ofMinutes(4)), three.steps().getFirst().at());
        assertEquals(ROSE.plus(Duration.ofMinutes(12)), three.steps().getLast().at());
        assertEquals(9, three.poison().playerTiles().size());
        assertEquals(9, three.poison().rivalTiles().size());
        assertEquals(3, three.poison().spreads());
        assertEquals(ROSE.plus(Duration.ofMinutes(16)), three.poison().nextSpreadAt());
        // Each new tile touches one it already covered, and none is covered twice.
        List<Tile> tiles = three.poison().playerTiles();
        assertEquals(tiles.size(), new HashSet<>(tiles).size());
        for (int i = 6; i < tiles.size(); i++) {
            Tile t = tiles.get(i);
            List<Tile> before = tiles.subList(0, i);
            assertTrue(before.stream().anyMatch(o -> Math.abs(o.x() - t.x()) + Math.abs(o.y() - t.y()) == 1), "tile " + t);
            assertTrue(t.x() >= 0 && t.y() >= 0 && t.x() < player.mapWidth() && t.y() < player.mapHeight());
        }
    }

    @Test
    void itSpreadsTheSameWayOnEveryReadWhetherInOneStepOrMany() {
        Poison risen = poison.rise(ROSE, player, rival);
        Poison atOnce = poison.spread(risen, player, rival, SEED, ROSE.plus(Duration.ofMinutes(40))).poison();
        Poison p = risen;
        for (int m = 1; m <= 40; m++) {
            p = poison.spread(p, player, rival, SEED, ROSE.plus(Duration.ofMinutes(m))).poison();
        }
        assertEquals(atOnce, p);
        Poison otherSeed = poison.spread(risen, player, rival, 7, ROSE.plus(Duration.ofMinutes(40))).poison();
        assertFalse(otherSeed.playerTiles().equals(atOnce.playerTiles()), "another campaign spreads another way");
    }

    @Test
    void pastHalfContainedItSpreadsHalfAsOftenAndOnceContainedItStops() {
        Poison half = poison.rise(ROSE, player, rival).withOfferings(30, 20, null);
        PoisonRules.Spread slow = poison.spread(half, player, rival, SEED, ROSE.plus(Duration.ofMinutes(20)));
        assertEquals(3, slow.steps().size(), "at 4, 12 and 20 minutes");
        assertEquals(ROSE.plus(Duration.ofMinutes(28)), slow.poison().nextSpreadAt());

        Poison contained = half.withOfferings(60, 40, ROSE);
        assertTrue(contained.playerTiles().isEmpty());
        assertNull(contained.nextSpreadAt());
        assertTrue(poison.spread(contained, player, rival, SEED, ROSE.plus(Duration.ofHours(2))).steps().isEmpty());
    }

    @Test
    void itNeverCoversMoreThanSixtyTilesOfACamp() {
        Poison risen = poison.rise(ROSE, player, rival);
        Poison long_ = poison.spread(risen, player, rival, SEED, ROSE.plus(Duration.ofHours(10))).poison();
        assertEquals(60, long_.playerTiles().size());
        assertEquals(60, long_.rivalTiles().size());
    }

    @Test
    void cleansedGroundIsReachedAgainFromTheShoreEdge() {
        Poison none = poison.rise(ROSE, player, rival).withPlayerTiles(List.of());
        Poison after = poison.spread(none, player, rival, SEED, ROSE.plus(Duration.ofMinutes(4))).poison();
        assertEquals(1, after.playerTiles().size());
        assertEquals(0, after.playerTiles().getFirst().x());
    }

    // ---------------------------------------------------------------- what it does to a camp

    @Test
    void fieldsOnThePoisonMakeHalfFromTheMomentItReachesThem() {
        Camp camp = rules.newCamp(Faction.DEVA, ROSE);
        List<Building> buildings = new ArrayList<>(camp.buildings());
        buildings.add(new Building("f", BuildingType.FIELDS, 0, 0, 1, null));
        buildings.add(new Building("g", BuildingType.FIELDS, 4, 0, 1, null));
        Camp farmed = rules.settle(camp.withBuildings(buildings), ROSE).camp();
        farmed = rules.withTreasures(farmed, Set.of(), ROSE);
        double full = farmed.stock(Resource.GRAIN).ratePerHour();

        Instant reached = ROSE.plus(Duration.ofMinutes(30));
        Camp poisoned = rules.withPoison(farmed, Set.of(new Tile(1, 1)), reached);
        assertEquals(full - 120, poisoned.stock(Resource.GRAIN).ratePerHour(), 1e-9, "one field of two at half");
        // The half hour before the poison counted at the full rate.
        assertEquals(500 + full / 2, poisoned.stock(Resource.GRAIN).amount(), 1e-6);
        assertEquals(reached, poisoned.stock(Resource.GRAIN).asOf());
    }

    @Test
    void nothingNewCanBePlacedOnPoisonedGround() {
        Camp camp = rules.newCamp(Faction.DEVA, ROSE).withPoisoned(Set.of(new Tile(3, 3)));
        RuleViolation refused = assertThrows(RuleViolation.class,
                () -> rules.apply(camp, new PlaceBuilding(BuildingType.FIELDS, 2, 2), ROSE));
        assertEquals(RuleViolation.Reason.POISONED, refused.reason());
        rules.apply(camp, new PlaceBuilding(BuildingType.FIELDS, 4, 2), ROSE);
    }
}
