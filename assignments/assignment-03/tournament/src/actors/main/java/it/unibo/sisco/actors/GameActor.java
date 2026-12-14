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
 * If the match ends in a tie, the board is reset and the game is replayed.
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
            final int matchidex) {
        super(context);
        this.playerX = playerX;
        this.playerO = playerO;
        this.tournament = tournament;
        this.matchIndex = matchidex;
        startNewMatch();
    }

    /**
     * Creates a new referee actor for a match between two players.
     *
     * @param playerX    the player assigned mark {@link Mark#X}
     * @param playerO    the player assigned mark {@link Mark#O}
     * @param tournament the tournament coordinator to notify upon victory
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
     * Starts a new match by resetting the board and notifying players of their assigned marks.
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
     * Handles a move made by a player, updating the game state and notifying players of the next turn or the match outcome.
     *
     * @param msg the move message
     * @return the updated behavior
     */
    private Behavior<Command> onMove(final Move msg) {
        final ActorRef<PlayerActor.Command> expectedPlayer =
                this.currentTurn == Mark.X ? this.playerX : this.playerO;
        if (!msg.player().equals(expectedPlayer)) {
            return this;
        }

        if (this.currentTurn == Mark.X) {
            this.strategyX = msg.strategy();
        } else {
            this.strategyO = msg.strategy();
        }

        this.board = this.board.play(msg.cell(), this.currentTurn);
        final Mark winnerMark = this.board.winner();

        if (winnerMark != Mark.EMPTY) {
            final ActorRef<PlayerActor.Command> winner =
                    winnerMark == Mark.X ? this.playerX : this.playerO;
            final ActorRef<PlayerActor.Command> loser =
                    winnerMark == Mark.X ? this.playerO : this.playerX;
            loser.tell(new PlayerActor.Eliminated());
            final String winnerStrategy = winnerMark == Mark.X ? this.strategyX : this.strategyO;
            final String loserStrategy = winnerMark == Mark.X ? this.strategyO : this.strategyX;
            this.tournament.tell(new TournamentActor.GameWon(winner, winnerStrategy, loser, loserStrategy, this.matchIndex));
            return Behaviors.stopped();
        }

        if (this.board.isOver()) {
            this.tournament.tell(new TournamentActor.GameTied(
                    this.playerX, this.strategyX, this.playerO, this.strategyO));
            final var tmp = this.playerX;
            this.playerX = this.playerO;
            this.playerO = tmp;
            startNewMatch();
            return this;
        }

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
     * @param player the actor reference of the player making the move
     * @param cell   the chosen cell index (0-8)
     * @param strategy the strategy used by the player
     */
    public record Move(ActorRef<PlayerActor.Command> player, int cell, String strategy) implements Command {
    }
}
