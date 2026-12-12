package it.unibo.sisco.controller.api;

/**
 * Controls PDF inventory searches.
 *
 * @author Enrico Bartocetti
 */
public interface Controller {

    /**
     * Subscribes the controller to the view's search and stop requests.
     */
    void subscribe();

}
