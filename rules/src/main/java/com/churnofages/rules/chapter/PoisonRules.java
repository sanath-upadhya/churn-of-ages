package com.churnofages.rules.chapter;

import com.churnofages.rules.model.Camp;
import com.churnofages.rules.model.Tile;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.SplittableRandom;

/**
 * How Halahala, the poison, spreads in chapter three, as plain rules. It rises on a strip of
 * tiles along each camp's shore edge (the map's x = 0 side), then every so often spreads one tile
 * further in each camp, to a tile next to one it already covers. It spreads half as often once
 * containment passes {@link PoisonSettings#slowAtPercent()}, and stops when it's contained.
 *
 * <p>Like the rest of the rules, nothing ticks: {@link #spread} works out every spread that fell
 * due up to a moment, in time order. Which tile it reaches is drawn from the rival's seed and the
 * spread's number, so a camp's poison is the same however often it is read.
 */
public final class PoisonRules {

    /** Safety stop for {@link #spread}: far more spreads than a real visit can need. */
    private static final int MAX_STEPS = 500;

    private final PoisonSettings settings;

    public PoisonRules(PoisonSettings settings) {
        this.settings = settings;
    }

    public PoisonSettings settings() {
        return settings;
    }

    /** The poison as it rises at {@code at}: a strip along each camp's shore edge. */
    public Poison rise(Instant at, Camp player, Camp rival) {
        return new Poison(at, at.plus(settings.spreadEvery()), 0, startTiles(player), startTiles(rival), 0, 0, null);
    }

    /** The first tiles: the middle of the camp's x = 0 edge. */
    List<Tile> startTiles(Camp camp) {
        int h = camp.mapHeight();
        int n = Math.min(settings.startTiles(), h);
        int top = Math.max(0, h / 2 - n / 2);
        List<Tile> tiles = new ArrayList<>();
        for (int y = top; y < top + n; y++) {
            tiles.add(new Tile(0, y));
        }
        return tiles;
    }

    /**
     * Every spread that fell due by {@code now}, oldest first. Each takes the poison one tile
     * further in each camp, until the camp has {@link PoisonSettings#maxTiles()} of it.
     *
     * @param seed the rival's seed, so the poison spreads the same way on every read
     */
    public Spread spread(Poison poison, Camp player, Camp rival, long seed, Instant now) {
        Poison p = poison;
        List<Step> steps = new ArrayList<>();
        for (int i = 0; i < MAX_STEPS && !p.contained() && p.nextSpreadAt() != null && !p.nextSpreadAt().isAfter(now); i++) {
            Instant at = p.nextSpreadAt();
            int number = p.spreads() + 1;
            List<Tile> mine = grow(p.playerTiles(), player, seed, number, 1);
            List<Tile> theirs = grow(p.rivalTiles(), rival, seed, number, 2);
            p = p.spreadTo(at.plus(interval(p)), mine, theirs);
            steps.add(new Step(at, Set.copyOf(mine), Set.copyOf(theirs)));
        }
        return new Spread(p, List.copyOf(steps));
    }

    /** How long until the next spread: twice as long once containment passes the slow-down point. */
    private java.time.Duration interval(Poison p) {
        boolean slow = settings.percent(p.offered()) >= settings.slowAtPercent();
        return slow ? settings.spreadEvery().multipliedBy(2) : settings.spreadEvery();
    }

    /** The camp's poisoned tiles with one more, next to one already covered, if there's room. */
    private List<Tile> grow(List<Tile> tiles, Camp camp, long seed, int number, int side) {
        if (tiles.size() >= settings.maxTiles()) {
            return tiles;
        }
        Set<Tile> covered = new HashSet<>(tiles);
        Set<Tile> candidates = new LinkedHashSet<>();
        for (Tile t : tiles) {
            for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                Tile n = new Tile(t.x() + d[0], t.y() + d[1]);
                if (n.x() >= 0 && n.y() >= 0 && n.x() < camp.mapWidth() && n.y() < camp.mapHeight() && !covered.contains(n)) {
                    candidates.add(n);
                }
            }
        }
        if (candidates.isEmpty()) {
            // Everything it touched was cleansed: it seeps back in from the shore edge.
            List<Tile> edge = startTiles(camp).stream().filter(t -> !covered.contains(t)).toList();
            if (edge.isEmpty()) {
                return tiles;
            }
            candidates.addAll(edge);
        }
        List<Tile> ordered = new ArrayList<>(candidates);
        ordered.sort(Comparator.comparingInt(Tile::y).thenComparingInt(Tile::x));
        SplittableRandom random = new SplittableRandom(seed ^ (0x9E3779B97F4A7C15L * number) ^ (0xBF58476D1CE4E5B9L * side));
        List<Tile> next = new ArrayList<>(tiles);
        next.add(ordered.get(random.nextInt(ordered.size())));
        return next;
    }

    /**
     * What {@link #spread} worked out: the poison after its spreads, and each spread with the
     * tiles it left poisoned in each camp, so a camp can be settled up to each one in turn.
     */
    public record Spread(Poison poison, List<Step> steps) {
    }

    /** One spread: the moment it happened and the tiles poisoned in each camp from then on. */
    public record Step(Instant at, Set<Tile> playerTiles, Set<Tile> rivalTiles) {
    }
}
