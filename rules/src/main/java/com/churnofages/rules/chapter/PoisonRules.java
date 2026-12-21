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

    // ---------------------------------------------------------------- containment

    /**
     * {@code count} offerings, each adding a containment point, from the player or the rival. When
     * the two sides together reach the goal the poison is contained at {@code at}: it clears from
     * both camps and stops spreading. Paying for them is the caller's part.
     *
     * @throws IllegalStateException if the poison is already contained
     */
    public Poison offer(Poison poison, boolean byPlayer, int count, Instant at) {
        if (poison.contained()) {
            throw new IllegalStateException("The poison is already contained");
        }
        if (count < 1) {
            return poison;
        }
        int player = poison.playerOffered() + (byPlayer ? count : 0);
        int rival = poison.rivalOffered() + (byPlayer ? 0 : count);
        return poison.withOfferings(player, rival, player + rival >= settings.goal() ? at : null);
    }

    /**
     * The poison with this tile of one camp cleansed. It stays clear until the poison spreads back
     * to it. A tile it doesn't cover is left alone.
     */
    public Poison cleanse(Poison poison, boolean playerCamp, Tile tile) {
        List<Tile> tiles = playerCamp ? poison.playerTiles() : poison.rivalTiles();
        if (!tiles.contains(tile)) {
            return poison;
        }
        List<Tile> left = tiles.stream().filter(t -> !t.equals(tile)).toList();
        return playerCamp ? poison.withPlayerTiles(left) : poison.withRivalTiles(left);
    }

    /**
     * How many offerings the rival owes at {@code now}: enough to match the player's at its
     * difficulty's share, and at least one for every {@link PoisonSettings#rivalPace()} since the
     * poison rose. The second part is {@code paced}: those it makes even when it can't pay for
     * them, so the poison always ends.
     */
    public Owed rivalOwes(Poison poison, double match, Instant now) {
        if (poison.contained()) {
            return new Owed(0, 0);
        }
        long since = Math.max(0, java.time.Duration.between(poison.roseAt(), now).toMillis());
        int paced = (int) (since / settings.rivalPace().toMillis());
        int matched = (int) Math.floor(poison.playerOffered() * match + 1e-9);
        int room = settings.goal() - poison.offered();
        int total = Math.min(room, Math.max(0, Math.max(paced, matched) - poison.rivalOffered()));
        int pacedOwed = Math.min(total, Math.max(0, paced - poison.rivalOffered()));
        return new Owed(total, pacedOwed);
    }

    /**
     * Offerings the rival owes: {@code total} in all, of which {@code paced} it makes even
     * without the grain and tapas to pay for them.
     */
    public record Owed(int total, int paced) {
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
