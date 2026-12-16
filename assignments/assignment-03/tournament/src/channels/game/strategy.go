// Author: Alessandro Rebosio

package game

import (
	"math"
	"math/rand/v2"
)

// Strategy is the way a player chooses its moves during a game.
type Strategy int

// The strategies a player can adopt.
const (
	Random Strategy = iota
	Smart
)

// RandomStrategy returns Random or Smart with the same probability.
// A player calls it at the beginning of every game.
func RandomStrategy() Strategy {
	return Strategy(rand.IntN(2))
}

// Move returns the cell where mark me plays on board b, following the
// strategy. The board must not be over.
func (s Strategy) Move(b Board, me Mark) int {
	if s == Smart {
		return bestMove(b, me)
	}
	free := b.Free()
	return free[rand.IntN(len(free))]
}

// String returns the name of the strategy: "random" or "smart".
func (s Strategy) String() string {
	if s == Smart {
		return "smart"
	}
	return "random"
}

// bestMove returns the free cell with the highest minimax score for me.
func bestMove(b Board, me Mark) int {
	best, move := math.MinInt, -1
	for _, cell := range b.Free() {
		if s := minimax(b.Play(cell, me), me, me.Other()); s > best {
			best, move = s, cell
		}
	}
	return move
}

// minimax returns the score of board b for mark me, when it is the turn of
// mark turn and both players play their best from now on.
//
// The score is positive if me wins, negative if me loses and zero for a tie.
// A win counts more the sooner it comes, so the free cells left are added to
// it; in the same way, a later loss counts less.
func minimax(b Board, me, turn Mark) int {
	if w := b.Winner(); w != Empty {
		score := 1 + len(b.Free())
		if w != me {
			return -score
		}
		return score
	}
	free := b.Free()
	if len(free) == 0 {
		return 0
	}
	if turn == me {
		best := math.MinInt
		for _, cell := range free {
			best = max(best, minimax(b.Play(cell, turn), me, turn.Other()))
		}
		return best
	}
	best := math.MaxInt
	for _, cell := range free {
		best = min(best, minimax(b.Play(cell, turn), me, turn.Other()))
	}
	return best
}
