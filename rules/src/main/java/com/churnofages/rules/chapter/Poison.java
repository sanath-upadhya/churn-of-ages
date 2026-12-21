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
 */
public record Poison(Instant roseAt, Instant nextSpreadAt, int spreads, List<Tile> playerTiles, List<Tile> rivalTiles,
                     int playerOffered, int rivalOffered, Instant containedAt) {

    public Poison {
        Objects.requireNonNull(roseAt, "roseAt");
        playerTiles = List.copyOf(playerTiles);
        rivalTiles = List.copyOf(rivalTiles);
    }

    /** Containment points from both sides together. */
    public int offered() {
        return playerOffered + rivalOffered;
    }

    public boolean contained() {
        return containedAt != null;
    }

    Poison spreadTo(Instant next, List<Tile> player, List<Tile> rival) {
        return new Poison(roseAt, next, spreads + 1, player, rival, playerOffered, rivalOffered, containedAt);
    }

    /** The same poison with the player's tiles changed, as cleansing does. */
    public Poison withPlayerTiles(List<Tile> tiles) {
        return new Poison(roseAt, nextSpreadAt, spreads, tiles, rivalTiles, playerOffered, rivalOffered, containedAt);
    }

    /** The same poison with the rival's tiles changed, as cleansing does. */
    public Poison withRivalTiles(List<Tile> tiles) {
        return new Poison(roseAt, nextSpreadAt, spreads, playerTiles, tiles, playerOffered, rivalOffered, containedAt);
    }

    /** The same poison with these offerings, contained at {@code containedAt} or not yet. */
    public Poison withOfferings(int player, int rival, Instant contained) {
        List<Tile> p = contained == null ? playerTiles : List.of();
        List<Tile> r = contained == null ? rivalTiles : List.of();
        return new Poison(roseAt, contained == null ? nextSpreadAt : null, spreads, p, r, player, rival, contained);
    }

    /** The same poison, next spreading at {@code next}. */
    public Poison nextSpreadAt(Instant next) {
        return new Poison(roseAt, next, spreads, playerTiles, rivalTiles, playerOffered, rivalOffered, containedAt);
    }
}
