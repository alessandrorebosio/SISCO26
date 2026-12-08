package it.unibo.sisco.game.api;

import java.util.List;

/**
 * A tic-tac-toe grid, with cells numbered 0-8 row by row.
 *
 * <p>A board never changes: a move returns a new board. So a board can be shared, or sent in a message,
 * without any synchronization.
 *
 * @author Alessandro Rebosio
 */
public interface Board {

    /**
     * Returns the content of a cell.
     *
     * @param cell the cell, from 0 to 8
     * @return the mark in the cell, or {@link Mark#EMPTY} if nobody has played it
     * @throws IndexOutOfBoundsException if the cell is not between 0 and 8
     */
    Mark get(int cell);

    /**
     * Returns the board after a move. This board is left as it is.
     *
     * @param cell the cell to play, from 0 to 8
     * @param mark the mark of the player who moves
     * @return a new board, equal to this one but with the mark in the cell
     * @throws NullPointerException if the mark is null
     * @throws IndexOutOfBoundsException if the cell is not between 0 and 8
     * @throws IllegalArgumentException if the cell is not empty, or the mark is {@link Mark#EMPTY}
     */
    Board play(int cell, Mark mark);

    /**
     * Returns the player who has completed a row, a column or a diagonal.
     *
     * @return the mark of the winner, or {@link Mark#EMPTY} if nobody has won
     */
    Mark winner();

    /**
     * Returns the cells nobody has played yet.
     *
     * @return the empty cells, in increasing order, in a list that cannot be modified
     */
    List<Integer> free();

    /**
     * Reports whether the game is finished: a player has won, or no cell is left.
     *
     * @return true if no more moves can be played
     */
    boolean isOver();
}
