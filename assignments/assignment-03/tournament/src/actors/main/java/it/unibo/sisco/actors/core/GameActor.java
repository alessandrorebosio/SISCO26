package it.unibo.sisco.actors.core;

import org.apache.pekko.actor.typed.ActorRef;
import org.apache.pekko.actor.typed.Behavior;
import org.apache.pekko.actor.typed.javadsl.AbstractBehavior;
import org.apache.pekko.actor.typed.javadsl.ActorContext;
import org.apache.pekko.actor.typed.javadsl.Behaviors;
import org.apache.pekko.actor.typed.javadsl.Receive;

import it.unibo.sisco.actors.api.GameOver;
import it.unibo.sisco.actors.api.Message;
import it.unibo.sisco.actors.api.Move;
import it.unibo.sisco.actors.api.StartGame;
import it.unibo.sisco.actors.api.Turn;
import it.unibo.sisco.game.api.Board;
import it.unibo.sisco.game.api.Mark;
import it.unibo.sisco.game.core.GameBoard;

/**
 * Referee actor managing a single match between two {@link PlayerActor} instances.
 * If a game ends in a tie, the board is reset, the players swap marks, and the game is replayed;
 * the tournament is notified only once, when there is a winner.
 *
 * @author Matteo Monari
 */
public final class GameActor extends AbstractBehavior<Message> {

    private static final int BOARD_SIDE = 3;

    private final ActorRef<Message> tournament;
    private final int matchIndex;
    private ActorRef<Message> playerX;
    private ActorRef<Message> playerO;
    private Board board;
    private Mark currentTurn;
    private String strategyX;
    private String strategyO;
    private int ties;

    private GameActor(
            final ActorContext<Message> context,
            final ActorRef<Message> playerX,
            final ActorRef<Message> playerO,
            final ActorRef<Message> tournament,
            final int matchIndex) {
        super(context);
        this.playerX = playerX;
        this.playerO = playerO;
        this.tournament = tournament;
        this.matchIndex = matchIndex;
        startNewMatch();
    }

    /**
     * Creates a new referee actor for a match between two players.
     *
     * @param playerX    the player initially assigned mark {@link Mark#X}
     * @param playerO    the player initially assigned mark {@link Mark#O}
     * @param tournament the tournament coordinator to notify when the match has a winner
     * @param matchIndex the index of the match in the current round
     * @return the game referee behavior
     */
    public static Behavior<Message> create(
            final ActorRef<Message> playerX,
            final ActorRef<Message> playerO,
            final ActorRef<Message> tournament,
            final int matchIndex) {
        return Behaviors.setup(ctx -> new GameActor(ctx, playerX, playerO, tournament, matchIndex));
    }

    /**
     * Starts a new game by resetting the board, notifying players of their assigned marks,
     * and prompting player X for the opening move.
     */
    private void startNewMatch() {
        this.board = new GameBoard(BOARD_SIDE);
        this.currentTurn = Mark.X;
        final ActorRef<Message> self = getContext().getSelf();
        this.playerX.tell(new StartGame(Mark.X, self));
        this.playerO.tell(new StartGame(Mark.O, self));
        this.playerX.tell(new Turn(this.board));
    }

    @Override
    public Receive<Message> createReceive() {
        return newReceiveBuilder()
                .onMessage(Move.class, this::onMove)
                .build();
    }

    /**
     * Handles a move message from the active player and transitions the match state accordingly.
     *
     * @param msg the move message
     * @return the updated actor behavior
     */
    private Behavior<Message> onMove(final Move msg) {
        if (!isExpectedPlayer(msg.player())) {
            return this;
        }
        recordStrategy(msg.strategy());
        this.board = this.board.play(msg.cell(), this.currentTurn);

        final Mark winnerMark = this.board.winner();
        if (winnerMark != Mark.EMPTY) {
            return handleWin(winnerMark);
        }
        if (this.board.isOver()) {
            return handleTie();
        }
        return advanceTurn();
    }

    /**
     * Checks whether the sender of a move matches the player whose turn it currently is.
     *
     * @param sender the player actor that sent the move
     * @return {@code true} if it is {@code sender}'s turn, {@code false} otherwise
     */
    private boolean isExpectedPlayer(final ActorRef<Message> sender) {
        final ActorRef<Message> expected =
                this.currentTurn == Mark.X ? this.playerX : this.playerO;
        return sender.equals(expected);
    }

    /**
     * Records the strategy name reported by the player who just moved.
     *
     * @param strategy the name of the strategy used for the move
     */
    private void recordStrategy(final String strategy) {
        if (this.currentTurn == Mark.X) {
            this.strategyX = strategy;
        } else {
            this.strategyO = strategy;
        }
    }

    /**
     * Notifies the tournament coordinator of the result, then stops this referee actor.
     *
     * @param winnerMark the mark of the winning player
     * @return {@link Behaviors#stopped()}
     */
    private Behavior<Message> handleWin(final Mark winnerMark) {
        final boolean xWon = winnerMark == Mark.X;
        this.tournament.tell(new GameOver(
                this.matchIndex,
                xWon ? this.playerX : this.playerO,
                xWon ? this.strategyX : this.strategyO,
                xWon ? this.playerO : this.playerX,
                xWon ? this.strategyO : this.strategyX,
                this.ties));
        return Behaviors.stopped();
    }

    /**
     * Counts the tie, swaps the players' marks, and restarts the game.
     *
     * @return this actor behavior
     */
    private Behavior<Message> handleTie() {
        this.ties++;
        final ActorRef<Message> previousX = this.playerX;
        this.playerX = this.playerO;
        this.playerO = previousX;
        startNewMatch();
        return this;
    }

    /**
     * Switches the active turn to the opponent and prompts them with the updated board.
     *
     * @return this actor behavior
     */
    private Behavior<Message> advanceTurn() {
        this.currentTurn = this.currentTurn.other();
        final ActorRef<Message> nextPlayer =
                this.currentTurn == Mark.X ? this.playerX : this.playerO;
        nextPlayer.tell(new Turn(this.board));
        return this;
    }
}
