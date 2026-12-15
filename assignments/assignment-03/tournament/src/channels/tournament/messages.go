// Author: Alessandro Rebosio

package tournament

import "channels/game"

// turn is the message that asks a player for a move.
type turn struct {
	board game.Board
	mark  game.Mark
	reply chan<- int
}

// Result is the message a referee sends when its game has a winner.
type Result struct {
	Winner, Loser                 *Player
	WinnerStrategy, LoserStrategy game.Strategy
	Ties                          int
	slot                          int
}
