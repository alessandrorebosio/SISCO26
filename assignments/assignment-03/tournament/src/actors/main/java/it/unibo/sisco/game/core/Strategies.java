package it.unibo.sisco.game.core;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import com.google.common.base.Preconditions;

import it.unibo.sisco.game.api.Board;
import it.unibo.sisco.game.api.Mark;
import it.unibo.sisco.game.api.Strategy;

/**
 * A collection of predefined strategies for the Tic-Tac-Toe game.
 */
public final class Strategies {

    private static final int SIDE = 3;
private static final int BOARD_CELLS = SIDE * SIDE;

    /**
     * Prevents instantiation of this utility class.
     */
    private Strategies() {
        throw new UnsupportedOperationException("Utility class cannot be instantiated");
    }

    /**
     * Returns the strategy that plays at random.
     *
     * @return the random strategy
     */
    public static Strategy random() {
        return new Strategy() {

            @Override
            public int move(final Board board, final Mark mark) {
                checkMove(board, mark);
                final List<Integer> free = board.free();
                return free.get(ThreadLocalRandom.current().nextInt(free.size()));
            }

            @Override
            public String toString() {
                return "random";
            }
        };
    }

    /**
     * Returns the strategy that plays the best move.
     *
     * @return the smart strategy
     */
    public static Strategy smart() {
        return new Strategy() {

            @Override
            public int move(final Board board, final Mark mark) {
                checkMove(board, mark);
                final List<Integer> free = board.free();
                if (free.size() == BOARD_CELLS) {
                    return free.get(ThreadLocalRandom.current().nextInt(free.size()));
                }
                return bestMove(board, mark);
            }

            @Override
            public String toString() {
                return "smart";
            }
        };
    }

    /**
     * Checks the arguments of {@link Strategy#move(Board, Mark)}.
     *
     * @param board the current board
     * @param mark  the mark of the player who moves
     */
    private static void checkMove(final Board board, final Mark mark) {
        Preconditions.checkNotNull(board, "The board is null");
        Preconditions.checkNotNull(mark, "The mark is null");
        Preconditions.checkArgument(mark != Mark.EMPTY, "A move needs the mark of a player");
        Preconditions.checkArgument(!board.isOver(), "The game is over");
    }

    /**
     * Chooses at random among the free cells that have the best minimax score.
     *
     * @param board the current board
     * @param mark  the mark of the player who moves
     * @return one of the best cells
     */
    private static int bestMove(final Board board, final Mark mark) {
        final Map<Integer, Integer> scores = board.free().stream()
                .collect(Collectors.toMap(
                        Function.identity(),
                        cell -> minimax(board.play(cell, mark), mark, mark.other())));
        final int best = Collections.max(scores.values());
        final List<Integer> bestCells = scores.entrySet().stream()
                .filter(entry -> entry.getValue() == best)
                .map(Map.Entry::getKey)
                .toList();
        return bestCells.get(ThreadLocalRandom.current().nextInt(bestCells.size()));
    }

    /**
     * Returns the score of a board for a player, when both players play their best
     * from now on.
     *
     * <p>
     * A win counts more the sooner it comes, so the free cells left are added to
     * it; in the same way, a
     * later loss counts less.
     *
     * @param board the board to score
     * @param me    the mark of the player the score is for
     * @param turn  the mark of the player who moves next
     * @return a positive score if me wins, a negative one if me loses, zero for a
     *         tie
     */
    private static int minimax(final Board board, final Mark me, final Mark turn) {
        final Mark winner = board.winner();
        final List<Integer> free = board.free();
        if (winner != Mark.EMPTY) {
            final int score = 1 + free.size();
            return winner == me ? score : -score;
        }
        if (free.isEmpty()) {
            return 0;
        }
        final IntStream scores = free.stream().mapToInt(cell -> minimax(board.play(cell, turn), me, turn.other()));
        return (turn == me ? scores.max() : scores.min()).orElseThrow();
    }
}
