package it.unibo.sisco;

import org.apache.pekko.actor.typed.ActorSystem;

import it.unibo.sisco.actors.core.TournamentActor;

/**
 * Entry point for the actor-based Tic-Tac-Toe tournament using Apache Pekko.
 *
 * @author Matteo Monari
 */
@SuppressWarnings("PMD.SystemPrintln")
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
        final int rounds;
        try {
            rounds = args.length > 0 ? Integer.parseInt(args[0]) : DEFAULT_ROUNDS;
        } catch (final NumberFormatException e) {
            System.err.println("Invalid number of rounds: '" + args[0] + "'");
            printUsage();
            return;
        }
        if (rounds < 1 || rounds > TournamentActor.MAX_ROUNDS) {
            System.err.println("The number of rounds must be between 1 and "
                    + TournamentActor.MAX_ROUNDS + ": " + rounds);
            printUsage();
            return;
        }
        ActorSystem.create(TournamentActor.create(rounds), "tic-tac-toe-tournament");
    }

    private static void printUsage() {
        System.err.println("Usage: Main [rounds]   (players = 2^rounds, default " + DEFAULT_ROUNDS + ")");
    }
}
