package it.unibo.sisco.controller.api;

import java.io.File;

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

    /**
     * Starts a PDF inventory search.
     *
     * @param directory the directory to search
     */
    void startSearch(File directory);

    /**
     * Stops the current PDF inventory search, if any.
     */
    void stopSearch();
}
