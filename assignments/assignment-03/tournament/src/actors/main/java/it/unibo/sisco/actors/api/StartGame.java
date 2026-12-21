package it.unibo.sisco.actors.api;

import org.apache.pekko.actor.typed.ActorRef;

import it.unibo.sisco.game.api.Mark;

/**
 * Notifies a player that a new game is starting with the assigned mark and referee.
 *
 * @author Matteo Monari
 * @param mark    the mark assigned to the player
 * @param referee the referee actor managing the game
 */
public record StartGame(Mark mark, ActorRef<Message> referee) implements Message {
}
