// Author: Alessandro Rebosio

package tournament

import "fmt"

// Play runs a tournament of 2^m players and returns the winner.
//
// At every round the games run at the same time, one goroutine each; the
// next round starts only when all of them have a winner. After every round
// report is called with its results, in the order of the games.
func Play(m int, report func(round int, results []Result)) *Player {
	players := make([]*Player, 1<<m)
	for i := range players {
		players[i] = newPlayer(fmt.Sprintf("P%d", i+1))
	}
	for round := 1; len(players) > 1; round++ {
		games := len(players) / 2
		results := make(chan Result)
		for i := range games {
			go referee(i, players[2*i], players[2*i+1], results)
		}
		ordered := make([]Result, games)
		winners := make([]*Player, games)
		for range games {
			r := <-results
			r.Loser.stop()
			ordered[r.slot] = r
			winners[r.slot] = r.Winner
		}
		report(round, ordered)
		players = winners
	}
	players[0].stop()
	return players[0]
}
