package it.unibo.sisco.actors.core;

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

import it.unibo.sisco.actors.api.GameOver;
import it.unibo.sisco.actors.api.Message;

/**
 * Root coordinator actor managing the knockout Tic-Tac-Toe tournament across {@code m} rounds
 * for {@code N = 2^m} bot players. The results of a round are shown, in match order,
 * when all its matches are over.
 *
 * @author Matteo Monari
 */
@SuppressWarnings("PMD.SystemPrintln")
public final class TournamentActor extends AbstractBehavior<Message> {

    /** Maximum number of rounds supported ({@code 2^10 = 1024} players). */
    public static final int MAX_ROUNDS = 10;

    private final Map<Integer, GameOver> roundResults;
    private int currentRound;
    private int expectedGames;

    private TournamentActor(final ActorContext<Message> context, final int rounds) {
        super(context);
        Preconditions.checkArgument(rounds > 0 && rounds <= MAX_ROUNDS,
                "The number of rounds must be positive and less than or equal to %s: %s",
                MAX_ROUNDS, rounds);
        this.roundResults = new TreeMap<>();
        this.currentRound = 1;
        this.expectedGames = 0;
        startRound(spawnPlayers(1 << rounds));
    }

    /**
     * Creates the tournament coordinator actor for {@code 2^rounds} players.
     *
     * @param rounds the number of tournament rounds {@code m}
     * @return the tournament actor behavior
     */
    public static Behavior<Message> create(final int rounds) {
        return Behaviors.setup(ctx -> new TournamentActor(ctx, rounds));
    }

    /**
     * Spawns the initial pool of players, named P1, P2, ..., PN.
     *
     * @param numPlayers total number of players ({@code 2^m})
     * @return an unmodifiable list of player actor references
     */
    private List<ActorRef<Message>> spawnPlayers(final int numPlayers) {
        return IntStream.range(0, numPlayers)
                .mapToObj(i -> getContext().spawn(PlayerActor.create(), "P" + (i + 1)))
                .toList();
    }

    /**
     * Pairs the active participants two by two and spawns a {@link GameActor} referee for each match.
     *
     * @param participants the ordered list of players advancing to the current round
     */
    private void startRound(final List<ActorRef<Message>> participants) {
        this.roundResults.clear();
        this.expectedGames = participants.size() / 2;

        final ActorRef<Message> self = getContext().getSelf();
        for (int i = 0; i < participants.size(); i += 2) {
            final int matchIndex = i / 2;
            final String gameName = "game-r" + this.currentRound + "-m" + matchIndex;
            getContext().spawn(
                    GameActor.create(participants.get(i), participants.get(i + 1), self, matchIndex),
                    gameName);
        }
    }

    @Override
    public Receive<Message> createReceive() {
        return newReceiveBuilder()
                .onMessage(GameOver.class, this::onGameOver)
                .build();
    }

    /**
     * Stores the result of a completed match and eliminates the loser; when all the matches of
     * the round are over, shows the results and advances the tournament.
     *
     * @param msg the match result message
     * @return the updated actor behavior
     */
    private Behavior<Message> onGameOver(final GameOver msg) {
        this.roundResults.put(msg.matchIndex(), msg);
        eliminate(msg.loser());
        if (this.roundResults.size() < this.expectedGames) {
            return this;
        }
        return finishRound();
    }

    /**
     * Stops a player that has lost its match. Players are children of this actor,
     * so only the tournament can stop them.
     *
     * @param player the eliminated player
     */
    private void eliminate(final ActorRef<Message> player) {
        getContext().stop(player);
    }

    /**
     * Shows the results of the round in match order, then starts the next round
     * or announces the winner of the tournament.
     *
     * @return the updated actor behavior
     */
    private Behavior<Message> finishRound() {
        System.out.println("Round " + this.currentRound);
        this.roundResults.values().forEach(r -> System.out.println("  "
                + r.winner().path().name() + " (" + r.winnerStrategy() + ") beats "
                + r.loser().path().name() + " (" + r.loserStrategy() + ") after "
                + r.ties() + " ties"));

        final List<ActorRef<Message>> winners = this.roundResults.values().stream()
                .map(GameOver::winner)
                .toList();
        if (winners.size() == 1) {
            System.out.println("Winner: " + winners.get(0).path().name());
            getContext().getSystem().terminate();
            return Behaviors.stopped();
        }
        this.currentRound++;
        startRound(winners);
        return this;
    }
}
