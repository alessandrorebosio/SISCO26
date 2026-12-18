package it.unibo.sisco.actors.api;

import org.apache.pekko.actor.typed.ActorRef;

/**
 * Result of a match, sent by the referee to the tournament once there is a winner.
 *
 * @author Matteo Monari
 * @param matchIndex     the index of the match within the round
 * @param winner         the winning player
 * @param winnerStrategy the name of the strategy used by the winner
 * @param loser          the losing player
 * @param loserStrategy  the name of the strategy used by the loser
 * @param ties           the number of ties played before the decisive game
 */
public record GameOver(
        int matchIndex,
        ActorRef<Message> winner,
        String winnerStrategy,
        ActorRef<Message> loser,
        String loserStrategy,
        int ties) implements Message {
}
