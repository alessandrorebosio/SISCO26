package it.unibo.sisco.actors.api;

import it.unibo.sisco.game.api.Board;

/**
 * Notifies a player that it is their turn to move on the given board.
 *
 * @author Matteo Monari
 * @param board the current immutable board
 */
public record Turn(Board board) implements Message {
}
