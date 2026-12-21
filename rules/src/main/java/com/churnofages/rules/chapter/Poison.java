package com.churnofages.rules.chapter;

import com.churnofages.rules.model.Tile;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * Where Halahala, the poison, stands in chapter three: the tiles it covers in each camp, when it
 * next spreads, and how much each side has offered to contain it.
 *
 * @param roseAt        when the poison rose
 * @param nextSpreadAt  when it next spreads one tile further in each camp; null once contained
 * @param spreads       spreads so far, used to give each its own seed
 * @param playerTiles   the tiles it covers in the player's camp, oldest first
 * @param rivalTiles    the tiles it covers in the rival's camp, oldest first
 * @param playerOffered containment points the player has offered
 * @param rivalOffered  containment points the rival has offered
 * @param containedAt   when the two sides' offerings reached the goal; null until then
 * @param events        what the rival did and where the poison reached your buildings, oldest
 *                      first, the last {@link #KEPT_EVENTS} only
 */
public record Poison(Instant roseAt, Instant nextSpreadAt, int spreads, List<Tile> playerTiles, List<Tile> rivalTiles,
                     int playerOffered, int rivalOffered, Instant containedAt, List<PoisonEvent> events) {

    /** How many events the poison keeps for the player to read back. */
    public static final int KEPT_EVENTS = 12;

    public Poison {
        Objects.requireNonNull(roseAt, "roseAt");
        playerTiles = List.copyOf(playerTiles);
        rivalTiles = List.copyOf(rivalTiles);
        events = events == null ? List.of()
                : List.copyOf(events.subList(Math.max(0, events.size() - KEPT_EVENTS), events.size()));
    }

    /** A poison with nothing noted yet. */
    public Poison(Instant roseAt, Instant nextSpreadAt, int spreads, List<Tile> playerTiles, List<Tile> rivalTiles,
                  int playerOffered, int rivalOffered, Instant containedAt) {
        this(roseAt, nextSpreadAt, spreads, playerTiles, rivalTiles, playerOffered, rivalOffered, containedAt, List.of());
    }

    /** The same poison with these events noted after the ones it has. */
    public Poison withEvents(List<PoisonEvent> more) {
        if (more.isEmpty()) {
            return this;
        }
        List<PoisonEvent> all = new java.util.ArrayList<>(events);
        all.addAll(more);
        return new Poison(roseAt, nextSpreadAt, spreads, playerTiles, rivalTiles, playerOffered, rivalOffered,
                containedAt, all);
    }

    /** Containment points from both sides together. */
    public int offered() {
        return playerOffered + rivalOffered;
    }

    public boolean contained() {
        return containedAt != null;
    }

    Poison spreadTo(Instant next, List<Tile> player, List<Tile> rival) {
        return new Poison(roseAt, next, spreads + 1, player, rival, playerOffered, rivalOffered, containedAt, events);
    }

    /** The same poison with the player's tiles changed, as cleansing does. */
    public Poison withPlayerTiles(List<Tile> tiles) {
        return new Poison(roseAt, nextSpreadAt, spreads, tiles, rivalTiles, playerOffered, rivalOffered, containedAt, events);
    }

    /** The same poison with the rival's tiles changed, as cleansing does. */
    public Poison withRivalTiles(List<Tile> tiles) {
        return new Poison(roseAt, nextSpreadAt, spreads, playerTiles, tiles, playerOffered, rivalOffered, containedAt, events);
    }

    /** The same poison with these offerings, contained at {@code containedAt} or not yet. */
    public Poison withOfferings(int player, int rival, Instant contained) {
        List<Tile> p = contained == null ? playerTiles : List.of();
        List<Tile> r = contained == null ? rivalTiles : List.of();
        return new Poison(roseAt, contained == null ? nextSpreadAt : null, spreads, p, r, player, rival, contained, events);
    }

    /** The same poison, next spreading at {@code next}. */
    public Poison nextSpreadAt(Instant next) {
        return new Poison(roseAt, next, spreads, playerTiles, rivalTiles, playerOffered, rivalOffered, containedAt, events);
    }
}
