// Author: Alessandro Rebosio

// Package game holds the rules of tic-tac-toe, without any concurrency.
package game

import "slices"

// Board is a tic-tac-toe grid: cells 0-8, row by row.
//
// It is an array, so it is copied when assigned or passed: a move never
// changes the original board. The zero value is an empty board.
type Board [9]Mark

// lines are the rows, columns and diagonals that win the game.
var lines = [...][3]int{
	{0, 1, 2}, {3, 4, 5}, {6, 7, 8},
	{0, 3, 6}, {1, 4, 7}, {2, 5, 8},
	{0, 4, 8}, {2, 4, 6},
}

// Play returns a copy of the board with mark m in the given cell.
func (b Board) Play(cell int, m Mark) Board {
	b[cell] = m
	return b
}

// Winner returns the mark that has completed a line, or Empty if nobody has.
func (b Board) Winner() Mark {
	for _, l := range lines {
		if m := b[l[0]]; m != Empty && m == b[l[1]] && m == b[l[2]] {
			return m
		}
	}
	return Empty
}

// Free returns the empty cells, in increasing order.
func (b Board) Free() []int {
	free := make([]int, 0, len(b))
	for i, m := range b {
		if m == Empty {
			free = append(free, i)
		}
	}
	return free
}

// Over reports whether the game is finished: a player has won, or no cell is
// left.
func (b Board) Over() bool {
	return b.Winner() != Empty || !slices.Contains(b[:], Empty)
}
