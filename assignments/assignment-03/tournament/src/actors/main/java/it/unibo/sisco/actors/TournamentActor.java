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

    private static final int MAX_ROUDS = 10;
    private int currentRound;
    private int expectedGames;
    private final int totalRounds;
    private final Map<Integer, ActorRef<PlayerActor.Command>> roundWinners = new TreeMap<>();

    private TournamentActor(final ActorContext<Command> context, final int rounds) {
        super(context);
        Preconditions.checkArgument(rounds > 0 && rounds <= MAX_ROUDS,
            "The number of rounds must be positive and less than or equal to %s: %s", MAX_ROUDS, rounds);
        this.totalRounds = rounds;
        this.currentRound = 1;
        this.expectedGames = 0;
        final int numPlayers = 1 << rounds;
        final List<ActorRef<PlayerActor.Command>> players = IntStream.range(0, numPlayers)
                .mapToObj(i -> context.spawn(PlayerActor.create(), "player-" + i))
                .toList();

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

    private void startRound(final List<ActorRef<PlayerActor.Command>> participants) {
        this.roundWinners.clear();
        this.expectedGames = participants.size() / 2;
        System.out.println("\n--- Round " + this.currentRound + " of " + this.totalRounds
                + " ---");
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

    private Behavior<Command> onGameTied(final GameTied msg) {
        System.out.println("TIE between "
        + msg.playerX().path().name() + " " + msg.strategyX() + " and "
        + msg.playerO().path().name() + " " + msg.strategyO() + " - replaying...");
        return this;
    }

    private Behavior<Command> onGameWon(final GameWon msg) {
        this.roundWinners.put(msg.matchIndex(), msg.winner());
        System.out.println(msg.winner().path().name() + " (" + msg.winnerStrategy() + ") defeated "
            + msg.loser().path().name() + " (" + msg.loserStrategy() + ")");

        if (this.roundWinners.size() == this.expectedGames) {
            if (this.roundWinners.size() == 1) {
                final var champion = this.roundWinners.get(0);
                System.out.println("\n=== Tournament Winner: " + champion.path().name() + " ===");
                return Behaviors.stopped();
            }
            this.currentRound++;
            startRound(List.copyOf(this.roundWinners.values()));
        }
        return this;
    }

    /**
     * Protocol of messages accepted by {@link TournamentActor}.
     */
    public sealed interface Command permits GameWon, GameTied {
    }

    /**
     * Message sent by a {@link GameActor} when a match concludes with a winner.
     *
     * @param winner the winning player actor
     * @param loser  the losing player actor
     * @param winnerStrategy the strategy used by the winning player
     * @param loserStrategy the strategy used by the losing player
     * @param matchIndex the index of the match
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
     * @param strategyX the strategy used by player X
     * @param playerO   the player playing as O
     * @param strategyO the strategy used by player O
     */
    public record GameTied(
            ActorRef<PlayerActor.Command> playerX,
            String strategyX,
            ActorRef<PlayerActor.Command> playerO,
            String strategyO) implements Command {
    }
}
