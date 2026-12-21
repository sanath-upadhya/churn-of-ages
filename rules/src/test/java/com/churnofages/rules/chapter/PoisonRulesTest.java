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

    // ---------------------------------------------------------------- containment

    private final ChapterRules chapter = new ChapterRules(rules,
            new com.churnofages.rules.raid.RaidRules(rules, com.churnofages.rules.raid.RaidSettings.standard()));

    private Camp withStores(Camp camp, double grain, double tapas) {
        java.util.Map<Resource, com.churnofages.rules.model.ResourceStock> r = new java.util.EnumMap<>(camp.resources());
        r.put(Resource.GRAIN, new com.churnofages.rules.model.ResourceStock(grain, 0, ROSE));
        r.put(Resource.TAPAS, new com.churnofages.rules.model.ResourceStock(tapas, 0, ROSE));
        return camp.withResources(r);
    }

    @Test
    void offeringsAddUpFromBothSidesAndReachingTheGoalContainsIt() {
        Poison p = poison.rise(ROSE, player, rival);
        Poison some = poison.offer(p, true, 5, ROSE.plusSeconds(60));
        assertEquals(5, some.playerOffered());
        assertFalse(some.contained());
        Poison nearly = poison.offer(some, false, 94, ROSE.plusSeconds(120));
        assertEquals(99, nearly.offered());
        assertFalse(nearly.contained());

        Instant done = ROSE.plusSeconds(180);
        Poison contained = poison.offer(nearly, true, 1, done);
        assertTrue(contained.contained());
        assertEquals(done, contained.containedAt());
        assertTrue(contained.playerTiles().isEmpty() && contained.rivalTiles().isEmpty(), "it clears from both camps");
        assertNull(contained.nextSpreadAt());
        assertThrows(IllegalStateException.class, () -> poison.offer(contained, true, 1, done));
        assertEquals(100, PoisonSettings.standard().percent(contained.offered()));
    }

    @Test
    void cleansingClearsOneTileOfOneCampOnly() {
        Poison p = poison.rise(ROSE, player, rival);
        Poison cleansed = poison.cleanse(p, true, new Tile(0, 7));
        assertEquals(5, cleansed.playerTiles().size());
        assertFalse(cleansed.playerTiles().contains(new Tile(0, 7)));
        assertEquals(6, cleansed.rivalTiles().size());
        assertEquals(cleansed, poison.cleanse(cleansed, true, new Tile(0, 7)), "a clean tile stays as it is");
    }

    @Test
    void theRivalMatchesYourOfferingsByDifficultyAndKeepsAPaceOfItsOwn() {
        Poison p = poison.offer(poison.rise(ROSE, player, rival), true, 10, ROSE.plusSeconds(60));
        assertEquals(10, poison.rivalOwes(p, 1.0, ROSE.plusSeconds(60)).total());
        assertEquals(7, poison.rivalOwes(p, 0.7, ROSE.plusSeconds(60)).total());
        assertEquals(12, poison.rivalOwes(p, 1.2, ROSE.plusSeconds(60)).total());
        assertEquals(0, poison.rivalOwes(p, 1.0, ROSE.plusSeconds(60)).paced());

        Poison idle = poison.rise(ROSE, player, rival);
        PoisonRules.Owed hour = poison.rivalOwes(idle, 1.0, ROSE.plus(Duration.ofMinutes(61)));
        assertEquals(3, hour.total(), "one every 20 minutes even when you offer nothing");
        assertEquals(3, hour.paced());
    }

    @Test
    void theRivalPaysForWhatItCanAndAlwaysMakesItsPacedOfferings() {
        Poison idle = poison.rise(ROSE, player, rival);
        Instant hour = ROSE.plus(Duration.ofMinutes(61));
        ChapterRules.RivalContainment broke = chapter.rivalContains(poison, idle, withStores(rival, 0, 0), 1.0, hour);
        assertEquals(3, broke.offerings(), "paced offerings go ahead unpaid");
        assertEquals(3, broke.poison().rivalOffered());

        Poison matched = poison.offer(idle, true, 10, ROSE.plusSeconds(60));
        Camp someTapas = withStores(rival, 1_000, 25);
        ChapterRules.RivalContainment paid = chapter.rivalContains(poison, matched, someTapas, 1.0, ROSE.plusSeconds(90));
        assertEquals(2, paid.offerings(), "it can pay for two of the ten it would match");
        assertEquals(5, paid.rivalCamp().stock(Resource.TAPAS).amount(), 1e-9);
        assertEquals(900, paid.rivalCamp().stock(Resource.GRAIN).amount(), 1e-9);
    }

    @Test
    void theRivalCleansesUnderItsFieldsWhenItCanAfford() {
        List<Building> b = new ArrayList<>(rival.buildings());
        b.add(new Building("f", BuildingType.FIELDS, 0, 6, 1, null));
        Camp farmed = withStores(rival.withBuildings(b), 500, 50);
        Poison p = poison.rise(ROSE, player, farmed);
        ChapterRules.RivalContainment rc = chapter.rivalContains(poison, p, farmed, 1.0, ROSE.plusSeconds(30));
        assertEquals(5, rc.poison().rivalTiles().size());
        assertFalse(rc.poison().rivalTiles().contains(new Tile(0, 6)));
        assertEquals(35, rc.rivalCamp().stock(Resource.TAPAS).amount(), 1e-9);
    }

    @Test
    void endingThePoisonLeavesTheBlessingWithTheSideThatOfferedMore() {
        ChapterSpec three = Chapters.standard().chapter(3);
        TreasureState risen = TreasureState.eventRose(ROSE);
        TreasureState yours = chapter.endEvent(three, risen, ROSE.plusSeconds(600), TreasureState.Holder.PLAYER);
        assertTrue(yours.won());
        assertTrue(yours.playerHolds());
        TreasureState theirs = chapter.endEvent(three, risen, ROSE.plusSeconds(600), TreasureState.Holder.RIVAL);
        assertTrue(theirs.won());
        assertTrue(theirs.rivalHolds());
        assertEquals(15, com.churnofages.rules.churn.Treasure.HALAHALA.pullBonusPercent());
    }

    // ---------------------------------------------------------------- what happened

    @Test
    void theRivalsOfferingsAndCleansingAreNotedForThePlayer() {
        Instant hour = ROSE.plus(Duration.ofMinutes(61));
        List<Building> b = new ArrayList<>(rival.buildings());
        b.add(new Building("f", BuildingType.FIELDS, 0, 6, 1, null));
        Camp farmed = withStores(rival.withBuildings(b), 500, 50);
        ChapterRules.RivalContainment rc = chapter.rivalContains(poison, poison.rise(ROSE, player, farmed), farmed, 1.0, hour);
        assertEquals(List.of(PoisonEvent.rivalOffered(hour, 3), PoisonEvent.rivalCleansed(hour)), rc.poison().events());
        // Stored poisons keep only the newest few.
        Poison many = rc.poison();
        for (int i = 0; i < Poison.KEPT_EVENTS + 3; i++) {
            many = many.withEvents(List.of(PoisonEvent.rivalOffered(hour.plusSeconds(i), 1)));
        }
        assertEquals(Poison.KEPT_EVENTS, many.events().size());
        assertEquals(hour.plusSeconds(Poison.KEPT_EVENTS + 2), many.events().getLast().at());
    }

    @Test
    void thePoisonReachingYourFieldsIsNotedOnceForEachField() {
        List<Building> b = new ArrayList<>(player.buildings());
        b.add(new Building("near", BuildingType.FIELDS, 0, 11, 1, null));
        b.add(new Building("far", BuildingType.TIMBER_YARD, 30, 20, 1, null));
        Camp farmed = player.withBuildings(b);
        Poison risen = poison.rise(ROSE, farmed, rival);
        Instant t1 = ROSE.plus(Duration.ofMinutes(4));
        Instant t2 = ROSE.plus(Duration.ofMinutes(8));
        java.util.Set<Tile> first = new HashSet<>(risen.playerTiles());
        first.add(new Tile(0, 11));
        java.util.Set<Tile> second = new HashSet<>(first);
        second.add(new Tile(1, 11));
        List<PoisonRules.Step> steps = List.of(new PoisonRules.Step(t1, first, Set.of()),
                new PoisonRules.Step(t2, second, Set.of()));
        Poison noted = chapter.noteReached(risen, risen.playerTiles(), steps, farmed);
        assertEquals(List.of(PoisonEvent.reached(t1, BuildingType.FIELDS)), noted.events());
    }
}
