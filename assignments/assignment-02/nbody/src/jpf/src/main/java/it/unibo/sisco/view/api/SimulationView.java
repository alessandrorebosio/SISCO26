package it.unibo.sisco.view.api;

import it.unibo.sisco.controller.api.Configuration;
import it.unibo.sisco.model.api.entity.Body;

import java.util.List;

/**
 * A view that displays the state of an N-body simulation and receives its
 * lifecycle notifications.
 *
 * <p>
 * Its methods are called by the thread that drives the simulation. State
 * updates are sent between steps, and lifecycle notifications are sent when
 * the corresponding event is processed.
 *
 * @author Enrico Bartocetti
 */
public interface SimulationView {

    /**
     * Prepares the view before the first step, for example resetting its
     * statistics.
     */
    void init();

    /**
     * Displays the current stage of the simulation.
     *
     * <p>
     * The bodies are the live ones of the model: the view must read them before
     * returning and must not keep any reference to them, since they change at the
     * next step.
     *
     * @param bodies    the bodies to display
     * @param nanos     accumulated computation time in nanoseconds
     * @param vt        the current virtual time
     * @param iteration the number of steps executed so far
     */
    void display(List<Body> bodies, long nanos, double vt, long iteration);

    /**
     * Notifies the view of the selected simulation implementation.
     *
     * @param config the selected simulation implementation
     */
    void selectedConfiguration(Configuration config);

    /**
     * Notifies the view that the simulation has finished.
     *
     * @param timeElapsedNanos the accumulated computation time in nanoseconds
     */
    void simulationOver(long timeElapsedNanos);

    /**
     * Notifies the view that continuous simulation execution has started or resumed.
     */
    void simulationStarted();

    /**
     * Notifies the view that continuous simulation execution has paused.
     */
    void simulationPaused();

    /**
     * Notifies the view that a single simulation step has been requested.
     */
    void simulationSingleStep();
}
