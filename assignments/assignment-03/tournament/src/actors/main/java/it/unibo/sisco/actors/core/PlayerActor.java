package it.unibo.sisco.actors.core;

import java.util.concurrent.ThreadLocalRandom;

import org.apache.pekko.actor.typed.ActorRef;
import org.apache.pekko.actor.typed.Behavior;
import org.apache.pekko.actor.typed.javadsl.AbstractBehavior;
import org.apache.pekko.actor.typed.javadsl.ActorContext;
import org.apache.pekko.actor.typed.javadsl.Behaviors;
import org.apache.pekko.actor.typed.javadsl.Receive;

import it.unibo.sisco.actors.api.Message;
import it.unibo.sisco.actors.api.Move;
import it.unibo.sisco.actors.api.StartGame;
import it.unibo.sisco.actors.api.Turn;
import it.unibo.sisco.game.api.Mark;
import it.unibo.sisco.game.api.Strategy;
import it.unibo.sisco.game.core.Strategies;

/**
 * Actor representing a bot player in the Tic-Tac-Toe tournament.
 * At the start of each game, it randomly chooses between the random and smart strategies.
 * Its lifecycle is managed by the {@link TournamentActor}, which stops it when it is eliminated.
 *
 * @author Matteo Monari
 */
public final class PlayerActor extends AbstractBehavior<Message> {

    private Mark mark;
    private Strategy strategy;
    private ActorRef<Message> currentGame;

    private PlayerActor(final ActorContext<Message> context) {
        super(context);
    }

    /**
     * Creates the initial behavior for a player actor.
     *
     * @return the player behavior
     */
    public static Behavior<Message> create() {
        return Behaviors.setup(PlayerActor::new);
    }

    @Override
    public Receive<Message> createReceive() {
        return newReceiveBuilder()
                .onMessage(StartGame.class, this::onStartGame)
                .onMessage(Turn.class, this::onTurn)
                .build();
    }

    /**
     * Stores the player's mark and referee, and randomly selects the strategy
     * for the new game.
     *
     * @param msg the game start notification message
     * @return this actor behavior
     */
    private Behavior<Message> onStartGame(final StartGame msg) {
        this.mark = msg.mark();
        this.currentGame = msg.referee();
        this.strategy = ThreadLocalRandom.current().nextBoolean()
                ? Strategies.smart()
                : Strategies.random();
        return this;
    }

    /**
     * Computes the next move using the active strategy and sends it to the referee.
     *
     * @param msg the turn notification containing the current board
     * @return this actor behavior
     */
    private Behavior<Message> onTurn(final Turn msg) {
        final int chosenCell = this.strategy.move(msg.board(), this.mark);
        this.currentGame.tell(new Move(getContext().getSelf(), chosenCell, this.strategy.toString()));
        return this;
    }
}
