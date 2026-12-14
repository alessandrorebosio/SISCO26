package it.unibo.sisco.actors;

import org.apache.pekko.actor.typed.ActorRef;
import org.apache.pekko.actor.typed.Behavior;
import org.apache.pekko.actor.typed.javadsl.AbstractBehavior;
import org.apache.pekko.actor.typed.javadsl.ActorContext;
import org.apache.pekko.actor.typed.javadsl.Behaviors;
import org.apache.pekko.actor.typed.javadsl.Receive;

import it.unibo.sisco.game.api.Board;
import it.unibo.sisco.game.api.Mark;
import it.unibo.sisco.game.core.GameBoard;

/**
 * Referee actor managing a single match between two {@link PlayerActor} instances.
 * If the match ends in a tie, the board is reset, the players swap marks, and the game is replayed.
 */
public final class GameActor extends AbstractBehavior<GameActor.Command> {

    private static final int BOARD_SIDE = 3;

    private ActorRef<PlayerActor.Command> playerX;
    private ActorRef<PlayerActor.Command> playerO;
    private final ActorRef<TournamentActor.Command> tournament;
    private final int matchIndex;
    private Board board;
    private Mark currentTurn;
    private String strategyX;
    private String strategyO;

    private GameActor(
            final ActorContext<Command> context,
            final ActorRef<PlayerActor.Command> playerX,
            final ActorRef<PlayerActor.Command> playerO,
            final ActorRef<TournamentActor.Command> tournament,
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
     * @param tournament the tournament coordinator to notify upon victory or tie
     * @param matchIndex the index of the match in the current round
     * @return the game referee behavior
     */
    public static Behavior<Command> create(
            final ActorRef<PlayerActor.Command> playerX,
            final ActorRef<PlayerActor.Command> playerO,
            final ActorRef<TournamentActor.Command> tournament,
            final int matchIndex) {
        return Behaviors.setup(ctx -> new GameActor(ctx, playerX, playerO, tournament, matchIndex));
    }

    /**
     * Starts a new match by resetting the board, notifying players of their assigned marks,
     * and prompting player X for the opening move.
     */
    private void startNewMatch() {
        this.board = new GameBoard(BOARD_SIDE);
        this.currentTurn = Mark.X;
        final ActorRef<Command> self = getContext().getSelf();
        this.playerX.tell(new PlayerActor.StartGame(Mark.X, self));
        this.playerO.tell(new PlayerActor.StartGame(Mark.O, self));
        this.playerX.tell(new PlayerActor.YourTurn(this.board));
    }

    @Override
    public Receive<Command> createReceive() {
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
    private Behavior<Command> onMove(final Move msg) {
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
    private boolean isExpectedPlayer(final ActorRef<PlayerActor.Command> sender) {
        final ActorRef<PlayerActor.Command> expected =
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
     * Notifies the eliminated player and the tournament coordinator of a decisive match outcome,
     * then stops this referee actor.
     *
     * @param winnerMark the mark of the winning player
     * @return {@link Behaviors#stopped()}
     */
    private Behavior<Command> handleWin(final Mark winnerMark) {
        final ActorRef<PlayerActor.Command> winner =
                winnerMark == Mark.X ? this.playerX : this.playerO;
        final ActorRef<PlayerActor.Command> loser =
                winnerMark == Mark.X ? this.playerO : this.playerX;
        final String winnerStrategy = winnerMark == Mark.X ? this.strategyX : this.strategyO;
        final String loserStrategy = winnerMark == Mark.X ? this.strategyO : this.strategyX;

        loser.tell(new PlayerActor.Eliminated());
        this.tournament.tell(new TournamentActor.GameWon(
                winner, winnerStrategy, loser, loserStrategy, this.matchIndex));
        return Behaviors.stopped();
    }

    /**
     * Reports a tied match to the tournament coordinator, swaps the players' marks,
     * and restarts the game.
     *
     * @return this actor behavior
     */
    private Behavior<Command> handleTie() {
        this.tournament.tell(new TournamentActor.GameTied(
                this.playerX, this.strategyX, this.playerO, this.strategyO));
        final ActorRef<PlayerActor.Command> previousX = this.playerX;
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
    private Behavior<Command> advanceTurn() {
        this.currentTurn = this.currentTurn.other();
        final ActorRef<PlayerActor.Command> nextPlayer =
                this.currentTurn == Mark.X ? this.playerX : this.playerO;
        nextPlayer.tell(new PlayerActor.YourTurn(this.board));
        return this;
    }

    /**
     * Protocol of messages accepted by {@link GameActor}.
     */
    public sealed interface Command permits Move {
    }

    /**
     * Represents a move played by a player on a specific board cell.
     *
     * @param player   the actor reference of the player making the move
     * @param cell     the chosen cell index (0-8)
     * @param strategy the name of the strategy used by the player
     */
    public record Move(ActorRef<PlayerActor.Command> player, int cell, String strategy) implements Command {
    }
}
