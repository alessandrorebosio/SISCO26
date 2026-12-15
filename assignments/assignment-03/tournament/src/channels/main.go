// Author: Alessandro Rebosio

// Command channels runs a tic-tac-toe tournament based on synchronous
// message passing.
//
// Usage: channels [m], for a tournament of 2^m players (default 3).
package main

import (
	"fmt"
	"os"
	"strconv"

	"channels/tournament"
)

func main() {
	m := 3
	if len(os.Args) > 1 {
		n, err := strconv.Atoi(os.Args[1])
		if err != nil || n < 1 {
			fmt.Fprintln(os.Stderr, "usage: channels [m], with m a positive number")
			os.Exit(1)
		}
		m = n
	}
	winner := tournament.Play(m, func(round int, results []tournament.Result) {
		fmt.Printf("Round %d\n", round)
		for _, r := range results {
			fmt.Printf("  %s (%s) beats %s (%s) after %d ties\n",
				r.Winner, r.WinnerStrategy, r.Loser, r.LoserStrategy, r.Ties)
		}
	})
	fmt.Println("Winner:", winner)
}
