// Author: Alessandro Rebosio

package tournament

import (
	"math/rand/v2"

	"channels/game"
)

// referee runs in its own goroutine and plays one game between a and b: it
// owns the board, asks each player for a move in turn and replays the game
// after every tie. Who plays X, and so moves first, is drawn at random for the
// first game and then alternates at every replay. When a player wins, it sends
// the result and ends.
func referee(slot int, a, b *Player, results chan<- Result) {
	if rand.IntN(2) == 0 {
		a, b = b, a // coin toss: who starts the first game
	}
	reply := make(chan int)
	for ties := 0; ; ties++ {
		players := map[game.Mark]*Player{game.X: a, game.O: b}
		strategies := map[game.Mark]game.Strategy{
			game.X: newGame(a),
			game.O: newGame(b),
		}
		var board game.Board
		for mark := game.X; !board.Over(); mark = mark.Other() {
			players[mark].turns <- turn{board: board, mark: mark, reply: reply}
			board = board.Play(<-reply, mark)
		}
		if w := board.Winner(); w != game.Empty {
			results <- Result{
				Winner:         players[w],
				Loser:          players[w.Other()],
				WinnerStrategy: strategies[w],
				LoserStrategy:  strategies[w.Other()],
				Ties:           ties,
				slot:           slot,
			}
			return
		}
		a, b = b, a // tie: the other player starts the replay
	}
}

// newGame tells p that a new game starts and returns the strategy it chose.
func newGame(p *Player) game.Strategy {
	reply := make(chan game.Strategy)
	p.games <- reply
	return <-reply
}
