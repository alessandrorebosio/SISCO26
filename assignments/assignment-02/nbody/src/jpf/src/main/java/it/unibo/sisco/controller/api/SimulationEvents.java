package it.unibo.sisco.controller.api;

import java.util.Set;

/**
 * Events that control the lifecycle of a simulation.
 *
 * @author Enrico Bartocetti
 */
public enum SimulationEvents {

    /**
     * Configures the simulation. Requires a {@link Configuration} payload.
     */
    SET_CONFIGURATION,

    /**
     * Starts or resumes continuous execution.
     */
    START,

    /**
     * Pauses continuous execution after the current step.
     */
    PAUSE,

    /**
     * Executes one step while configured or paused.
     */
    STEP,

    /**
     * Stops the simulation and terminates its lifecycle.
     */
    STOP;

    /**
     * Returns the events that may follow this event, or an empty set if this
     * event ends the simulation.
     *
     * @return the allowed next events
     */
    public Set<SimulationEvents> getNextPossibleEvents() {
        switch (this) {
            case START:
                return Set.of(PAUSE, STOP);
            case SET_CONFIGURATION:
                return Set.of(START, STEP);
            case PAUSE:
            case STEP:
                return Set.of(START, STEP, STOP);
            case STOP:
                return Set.of();
            default:
                throw new IllegalStateException("Unknown event: " + this);
        }
    }
}
