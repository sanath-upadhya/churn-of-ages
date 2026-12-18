package com.churnofages.rules.rival;

import com.churnofages.rules.model.Camp;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * The computer-run asura side of one player's campaign. Immutable, like the camp.
 *
 * <p>The rival's camp is a normal {@link Camp} with the asura faction, so later raids can
 * target its buildings and troops the same way they target a player's.
 *
 * @param seed        fixes every random choice the rival makes, so its turns can be worked out
 *                    again exactly (for tests, and if a save is lost and the turns rerun)
 * @param nextTurnAt  when the rival next looks at its camp and the rope
 * @param turnsTaken  how many turns it has had; with the seed, this picks each turn's random numbers
 * @param recentMoves its latest moves, newest last, at most {@link #RECENT_MOVES}
 */
public record Rival(Difficulty difficulty, long seed, Camp camp, Instant nextTurnAt, long turnsTaken,
                    List<RivalMove> recentMoves) {

    public static final int RECENT_MOVES = 8;

    public Rival {
        recentMoves = List.copyOf(recentMoves.size() > RECENT_MOVES
                ? recentMoves.subList(recentMoves.size() - RECENT_MOVES, recentMoves.size())
                : recentMoves);
    }

    Rival afterTurn(Camp newCamp, Instant next, List<RivalMove> moves) {
        List<RivalMove> all = new ArrayList<>(recentMoves);
        all.addAll(moves);
        return new Rival(difficulty, seed, newCamp, next, turnsTaken + 1, all);
    }

    public Rival withCamp(Camp newCamp) {
        return new Rival(difficulty, seed, newCamp, nextTurnAt, turnsTaken, recentMoves);
    }
}
