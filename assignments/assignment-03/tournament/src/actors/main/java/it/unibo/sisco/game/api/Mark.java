package it.unibo.sisco.game.api;

/**
 * The content of a cell of the board: either empty, or the mark of one of the two players.
 *
 * @author Alessandro Rebosio
 */
public enum Mark {

    /** A cell nobody has played yet. */
    EMPTY,

    /** The mark of the player who moves first. */
    X,

    /** The mark of the player who moves second. */
    O;

    /**
     * Returns the mark of the opponent: O for X and X for O. It is used to pass the turn from one player to
     * the other.
     *
     * @return the mark of the opponent, or {@link #EMPTY} for {@link #EMPTY}, which has no opponent
     */
    public Mark other() {
        return switch (this) {
            case X -> O;
            case O -> X;
            case EMPTY -> EMPTY;
        };
    }

    /**
     * Returns the mark as it is drawn on the board.
     *
     * @return "X", "O", or "." for an empty cell
     */
    @Override
    public String toString() {
        return switch (this) {
            case X -> "X";
            case O -> "O";
            case EMPTY -> ".";
        };
    }
}
