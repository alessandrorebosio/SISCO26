package it.unibo.sisco.actors;

import java.util.concurrent.ThreadLocalRandom;

import org.apache.pekko.actor.typed.ActorRef;
import org.apache.pekko.actor.typed.Behavior;
import org.apache.pekko.actor.typed.javadsl.AbstractBehavior;
import org.apache.pekko.actor.typed.javadsl.ActorContext;
import org.apache.pekko.actor.typed.javadsl.Behaviors;
import org.apache.pekko.actor.typed.javadsl.Receive;

import it.unibo.sisco.game.api.Board;
import it.unibo.sisco.game.api.Mark;
import it.unibo.sisco.game.api.Strategy;
import it.unibo.sisco.game.core.GameBoard;
import it.unibo.sisco.game.core.Strategies;

/**
 * Actor representing a bot player in the Tic-Tac-Toe tournament.
 * At the start of each game, it randomly chooses between the random and smart strategies.
 */
public final class PlayerActor extends AbstractBehavior<PlayerActor.Command> {

    private static final int BOARD_SIDE = 3;

    private Mark mark;
    private Strategy strategy;
    private ActorRef<GameActor.Command> currentGame;

    private PlayerActor(final ActorContext<Command> context) {
        super(context);
    }

    /**
     * Creates the initial behavior for a player actor.
     *
     * @return the player behavior
     */
    public static Behavior<Command> create() {
        return Behaviors.setup(PlayerActor::new);
    }

    @Override
    public Receive<Command> createReceive() {
        return newReceiveBuilder()
                .onMessage(StartGame.class, this::onStartGame)
                .onMessage(YourTurn.class, this::onYourTurn)
                .build();
    }

    private Behavior<Command> onStartGame(final StartGame msg) {
        this.mark = msg.mark();
        this.currentGame = msg.gameRef();
        this.strategy = ThreadLocalRandom.current().nextBoolean()
                ? Strategies.smart()
                : Strategies.random();

        if (this.mark == Mark.X) {
            final Board initialBoard = new GameBoard(BOARD_SIDE);
            final int chosenCell = this.strategy.move(initialBoard, this.mark);
            this.currentGame.tell(new GameActor.Move(getContext().getSelf(), chosenCell, this.strategy.toString()));
        }
        return this;
    }

    private Behavior<Command> onYourTurn(final YourTurn msg) {
        final int chosenCell = this.strategy.move(msg.board(), this.mark);
        this.currentGame.tell(new GameActor.Move(getContext().getSelf(), chosenCell, this.strategy.toString()));
        return this;
    }

    /**
     * Protocol of messages accepted by {@link PlayerActor}.
     */
    public sealed interface Command permits StartGame, YourTurn {
    }

    /**
     * Notifies the player that a new game is starting with the assigned mark and referee.
     *
     * @param mark    the mark assigned to this player ({@link Mark#X} or {@link Mark#O})
     * @param gameRef the referee actor managing this game
     */
    public record StartGame(Mark mark, ActorRef<GameActor.Command> gameRef) implements Command {
    }

    /**
     * Notifies the player that it is their turn to move on the given board.
     *
     * @param board the current immutable board state
     */
    public record YourTurn(Board board) implements Command {
    }
}
