// Author: Alessandro Rebosio

package tournament

import "channels/game"

// Player is a bot taking part in the tournament.
//
// It lives in its own goroutine and owns its strategy: the only way to talk
// to it is through its channels. They are unbuffered, so every message is a
// rendezvous: the sender waits until the player receives it.
type Player struct {
	name  string
	games chan chan<- game.Strategy
	turns chan turn
	quit  chan struct{}
}

// newPlayer creates a player and starts its goroutine.
func newPlayer(name string) *Player {
	p := &Player{
		name:  name,
		games: make(chan chan<- game.Strategy),
		turns: make(chan turn),
		quit:  make(chan struct{}),
	}
	go p.run()
	return p
}

// String returns the name of the player.
func (p *Player) String() string {
	return p.name
}

// stop ends the goroutine of the player. It must be called only once.
func (p *Player) stop() {
	close(p.quit)
}

// run is the body of the player's goroutine: it waits for a message on any
// of its channels and answers it, until it is stopped.
func (p *Player) run() {
	strategy := game.Random
	for {
		select {
		case reply := <-p.games:
			strategy = game.RandomStrategy()
			reply <- strategy
		case t := <-p.turns:
			t.reply <- strategy.Move(t.board, t.mark)
		case <-p.quit:
			return
		}
	}
}
