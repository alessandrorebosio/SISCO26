package it.unibo.sisco.actors;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.IntStream;

import org.apache.pekko.actor.typed.ActorRef;
import org.apache.pekko.actor.typed.Behavior;
import org.apache.pekko.actor.typed.javadsl.AbstractBehavior;
import org.apache.pekko.actor.typed.javadsl.ActorContext;
import org.apache.pekko.actor.typed.javadsl.Behaviors;
import org.apache.pekko.actor.typed.javadsl.Receive;

import com.google.common.base.Preconditions;

/**
 * Root coordinator actor managing the knockout Tic-Tac-Toe tournament across {@code m} rounds
 * for {@code N = 2^m} bot players.
 */
@SuppressWarnings("PMD.SystemPrintln")
public final class TournamentActor extends AbstractBehavior<TournamentActor.Command> {

    /** Maximum number of rounds supported. */
    public static final int MAX_ROUNDS = 10;

    private final int totalRounds;
    private final Map<Integer, ActorRef<PlayerActor.Command>> roundWinners;
    private int currentRound;
    private int expectedGames;

    private TournamentActor(final ActorContext<Command> context, final int rounds) {
        super(context);
        Preconditions.checkArgument(rounds > 0 && rounds <= MAX_ROUNDS,
                "The number of rounds must be positive and less than or equal to %s: %s",
                MAX_ROUNDS, rounds);
        this.totalRounds = rounds;
        this.roundWinners = new TreeMap<>();
        this.currentRound = 1;
        this.expectedGames = 0;

        final int numPlayers = 1 << rounds;
        final List<ActorRef<PlayerActor.Command>> players = spawnPlayers(numPlayers);
        System.out.println("Starting tournament with " + numPlayers + " players (" + rounds + " rounds)");
        startRound(players);
    }

    /**
     * Creates the tournament coordinator actor for {@code 2^rounds} players.
     *
     * @param rounds the number of tournament rounds {@code m}
     * @return the tournament actor behavior
     */
    public static Behavior<Command> create(final int rounds) {
        return Behaviors.setup(ctx -> new TournamentActor(ctx, rounds));
    }

    /**
     * Spawns the initial pool of {@link PlayerActor} participants.
     *
     * @param numPlayers total number of players ({@code 2^m})
     * @return an unmodifiable list of player actor references
     */
    private List<ActorRef<PlayerActor.Command>> spawnPlayers(final int numPlayers) {
        return IntStream.range(0, numPlayers)
                .mapToObj(i -> getContext().spawn(PlayerActor.create(), "player-" + i))
                .toList();
    }

    /**
     * Pairs the active participants two by two and spawns a {@link GameActor} referee for each match.
     *
     * @param participants the ordered list of players advancing to the current round
     */
    private void startRound(final List<ActorRef<PlayerActor.Command>> participants) {
        this.roundWinners.clear();
        this.expectedGames = participants.size() / 2;
        System.out.println("\n--- Round " + this.currentRound + " of " + this.totalRounds + " ---");

        final ActorRef<Command> self = getContext().getSelf();
        for (int i = 0; i < participants.size(); i += 2) {
            final int matchIndex = i / 2;
            final String gameName = "game-r" + this.currentRound + "-m" + matchIndex;
            getContext().spawn(
                    GameActor.create(participants.get(i), participants.get(i + 1), self, matchIndex),
                    gameName);
        }
    }

    @Override
    public Receive<Command> createReceive() {
        return newReceiveBuilder()
                .onMessage(GameWon.class, this::onGameWon)
                .onMessage(GameTied.class, this::onGameTied)
                .build();
    }

    /**
     * Logs a tied match before the referee restarts it.
     *
     * @param msg the tie notification message
     * @return this actor behavior
     */
    private Behavior<Command> onGameTied(final GameTied msg) {
        System.out.println("  [Round " + this.currentRound + "] TIE between "
                + msg.playerX().path().name() + " [" + msg.strategyX() + "] and "
                + msg.playerO().path().name() + " [" + msg.strategyO() + "] - replaying...");
        return this;
    }

    /**
     * Records the winner of a completed match and either advances to the next round
     * or concludes the tournament once all matches in the current round finish.
     *
     * @param msg the match victory notification message
     * @return the updated actor behavior
     */
    private Behavior<Command> onGameWon(final GameWon msg) {
        this.roundWinners.put(msg.matchIndex(), msg.winner());
        System.out.println("  [Round " + this.currentRound + "] "
                + msg.winner().path().name() + " (" + msg.winnerStrategy() + ") defeated "
                + msg.loser().path().name() + " (" + msg.loserStrategy() + ")");

        if (this.roundWinners.size() < this.expectedGames) {
            return this;
        }
        if (this.roundWinners.size() == 1) {
            return concludeTournament();
        }
        return advanceRound();
    }

    /**
     * Advances the tournament to the next round with the winners of the completed round.
     *
     * @return this actor behavior
     */
    private Behavior<Command> advanceRound() {
        this.currentRound++;
        startRound(List.copyOf(this.roundWinners.values()));
        return this;
    }

    /**
     * Announces the overall tournament champion, stops the remaining player actor,
     * and terminates the actor system.
     *
     * @return {@link Behaviors#stopped()}
     */
    private Behavior<Command> concludeTournament() {
        final ActorRef<PlayerActor.Command> champion = this.roundWinners.get(0);
        champion.tell(new PlayerActor.Eliminated());
        System.out.println("\n=== Tournament Winner: " + champion.path().name() + " ===");
        getContext().getSystem().terminate();
        return Behaviors.stopped();
    }

    /**
     * Protocol of messages accepted by {@link TournamentActor}.
     */
    public sealed interface Command permits GameWon, GameTied {
    }

    /**
     * Message sent by a {@link GameActor} when a match concludes with a winner.
     *
     * @param winner         the winning player actor
     * @param winnerStrategy the name of the strategy used by the winning player
     * @param loser          the losing player actor
     * @param loserStrategy  the name of the strategy used by the losing player
     * @param matchIndex     the index of the match within the current round
     */
    public record GameWon(
            ActorRef<PlayerActor.Command> winner,
            String winnerStrategy,
            ActorRef<PlayerActor.Command> loser,
            String loserStrategy,
            int matchIndex) implements Command {
    }

    /**
     * Message sent by a {@link GameActor} when a match ends in a tie and is replayed.
     *
     * @param playerX   the player playing as X
     * @param strategyX the name of the strategy used by player X
     * @param playerO   the player playing as O
     * @param strategyO the name of the strategy used by player O
     */
    public record GameTied(
            ActorRef<PlayerActor.Command> playerX,
            String strategyX,
            ActorRef<PlayerActor.Command> playerO,
            String strategyO) implements Command {
    }
}
