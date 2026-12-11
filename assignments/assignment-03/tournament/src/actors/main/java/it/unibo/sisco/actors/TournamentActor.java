package it.unibo.sisco.actors;

import java.util.ArrayList;
import java.util.List;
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

    private final int totalRounds;
    private int currentRound;
    private int expectedGames;
    private final List<ActorRef<PlayerActor.Command>> roundWinners;

    private TournamentActor(final ActorContext<Command> context, final int rounds) {
        super(context);
        Preconditions.checkArgument(rounds > 0, "The number of rounds must be positive: %s", rounds);
        this.totalRounds = rounds;
        this.currentRound = 1;
        this.roundWinners = new ArrayList<>();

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
            final ActorRef<PlayerActor.Command> p1 = participants.get(i);
            final ActorRef<PlayerActor.Command> p2 = participants.get(i + 1);
            final String gameName = "game-r" + this.currentRound + "-m" + (i / 2);
            getContext().spawn(GameActor.create(p1, p2, self), gameName);
        }
    }

    @Override
    public Receive<Command> createReceive() {
        return newReceiveBuilder()
                .onMessage(GameWon.class, this::onGameWon)
                .build();
    }

    private Behavior<Command> onGameWon(final GameWon msg) {
        this.roundWinners.add(msg.winner());
        System.out.println(msg.winner().path().name() + " (" + msg.winnerStrategy() + ") defeated "
            + msg.loser().path().name() + " (" + msg.loserStrategy() + ")");

        if (this.roundWinners.size() == this.expectedGames) {
            if (this.roundWinners.size() == 1) {
                final ActorRef<PlayerActor.Command> champion = this.roundWinners.getFirst();
                System.out.println("\n=== Tournament Winner: " + champion.path().name() + " ===");
                getContext().getSystem().terminate();
                return Behaviors.stopped();
            }
            this.currentRound++;
            startRound(List.copyOf(this.roundWinners));
        }
        return this;
    }

    /**
     * Protocol of messages accepted by {@link TournamentActor}.
     */
    public sealed interface Command permits GameWon {
    }

    /**
     * Message sent by a {@link GameActor} when a match concludes with a winner.
     *
     * @param winner the winning player actor
     * @param loser  the losing player actor
     * @param winnerStrategy the strategy used by the winning player
     * @param loserStrategy the strategy used by the losing player
     */
    public record GameWon(
            ActorRef<PlayerActor.Command> winner,
            String winnerStrategy,
            ActorRef<PlayerActor.Command> loser,
            String loserStrategy) implements Command {
    }
}
