package it.unibo.sisco.game.api;

/**
 * The way a player chooses its moves during a game.
 *
 * <p>The implementations have no state, so the same strategy can be used by many players at the same time.
 * Their {@code toString} returns the name of the strategy.
 *
 * @author Alessandro Rebosio
 */
@FunctionalInterface
public interface Strategy {

    /**
     * Chooses the next move.
     *
     * @param board the current board, which must not be over
     * @param mark the mark of the player who moves
     * @return the cell to play, one of {@link Board#free()}
     * @throws NullPointerException if the board or the mark is null
     * @throws IllegalArgumentException if the mark is {@link Mark#EMPTY}, or the board is over
     */
    int move(Board board, Mark mark);
}
