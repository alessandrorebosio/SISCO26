package it.unibo.sisco;

import org.apache.pekko.actor.typed.ActorSystem;

import it.unibo.sisco.actors.TournamentActor;

/**
 * Entry point for the actor-based Tic-Tac-Toe tournament using Apache Pekko.
 */
public final class Main {

    private static final int DEFAULT_ROUNDS = 3;

    private Main() {
    }

    /**
     * Starts the tournament with {@code 2^m} players, where {@code m} can be passed
     * as the first command-line argument (defaults to 3, i.e. 8 players).
     *
     * @param args optional number of rounds {@code m}
     */
    public static void main(final String[] args) {
        final int rounds = args.length > 0 ? Integer.parseInt(args[0]) : DEFAULT_ROUNDS;
        ActorSystem.create(TournamentActor.create(rounds), "tic-tac-toe-tournament");
    }
}
