package it.unibo.sisco.actors.api;

import org.apache.pekko.actor.typed.ActorRef;

/**
 * A move played by a player on a specific board cell.
 * 
 * @author Matteo Monari
 * @param player   the player making the move
 * @param cell     the chosen cell index (0-8)
 * @param strategy the name of the strategy used by the player
 */
public record Move(ActorRef<Message> player, int cell, String strategy) implements Message {
}
