package it.unibo.sisco.game.core;

import java.util.Collections;
import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import com.google.common.base.Preconditions;

import it.unibo.sisco.game.api.Board;
import it.unibo.sisco.game.api.Mark;

/**
 * A square {@link Board} of any side, kept in an unmodifiable list of cells:
 * every move builds a new list.
 *
 * @author Alessandro Rebosio
 */
public final class GameBoard implements Board {

    private final List<Mark> cells;

    private final int side;

    /**
     * Creates an empty board.
     *
     * @param side the number of cells on each side of the board
     * @throws IllegalArgumentException if the side is not positive
     */
    public GameBoard(final int side) {
        this(side, Collections.nCopies(side * side, Mark.EMPTY));
    }

    private GameBoard(final int side, final List<Mark> cells) {
        Preconditions.checkArgument(side > 0, "The side must be positive: %s", side);
        Preconditions.checkNotNull(cells, "The cells are null");
        Preconditions.checkArgument(cells.size() == side * side,
                "A board of side %s needs %s cells, not %s", side, side * side, cells.size());

        this.side = side;
        this.cells = cells;
    }

    @Override
    public Mark get(final int cell) {
        return this.cells.get(Preconditions.checkElementIndex(cell, this.cells.size()));
    }

    @Override
    public Board play(final int cell, final Mark mark) {
        Preconditions.checkNotNull(mark, "The mark is null");
        Preconditions.checkArgument(mark != Mark.EMPTY, "A move needs the mark of a player");
        Preconditions.checkState(!this.isOver(), "The game is over");
        Preconditions.checkArgument(this.get(cell) == Mark.EMPTY, "Cell %s is not empty", cell);

        return new GameBoard(this.side, IntStream.range(0, this.cells.size())
                .mapToObj(i -> i == cell ? mark : this.cells.get(i))
                .toList());
    }

    @Override
    public Mark winner() {
        return Stream.concat(
                IntStream.range(0, this.side).boxed()
                        .flatMap(i -> Stream.of(this.line(i * this.side, 1), this.line(i, this.side))),
                Stream.of(this.line(0, this.side + 1), this.line(this.side - 1, this.side - 1)))
                .map(line -> line.mapToObj(this.cells::get).reduce((a, b) -> a == b ? a : Mark.EMPTY).orElseThrow())
                .filter(mark -> mark != Mark.EMPTY)
                .findFirst()
                .orElse(Mark.EMPTY);
    }

    @Override
    public List<Integer> free() {
        return IntStream.range(0, this.cells.size())
                .filter(cell -> this.cells.get(cell) == Mark.EMPTY)
                .boxed()
                .toList();
    }

    @Override
    public boolean isOver() {
        return this.winner() != Mark.EMPTY || this.free().isEmpty();
    }

    /**
     * Returns a line of the board: side cells that start from a cell and go on with
     * a fixed step.
     *
     * @param start the first cell of the line
     * @param step  the distance between two cells of the line: 1 for a row, side
     *              for a column, side + 1 and
     *              side - 1 for the two diagonals
     * @return the cells of the line
     */
    private IntStream line(final int start, final int step) {
        return IntStream.iterate(start, cell -> cell + step).limit(this.side);
    }
}
