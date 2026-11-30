package it.unibo.sisco.controller.api;

import java.util.Optional;

import com.google.common.base.Preconditions;

import it.unibo.sisco.model.api.simulation.SimulatorTypes;

/**
 * Configuration of a simulation, as chosen by the user.
 *
 * @param simulator the selected simulator implementation
 * @param bodies the number of bodies, greater than 0
 * @param iterations the number of iterations, greater than 0
 * @param threadsNumber the number of threads for a configurable simulator, or empty for a
 *        simulator that does not allow configuring the thread count
 */
public record Configuration(SimulatorTypes simulator, int bodies, int iterations, Optional<Integer> threadsNumber) {

    /**
     * Creates a simulation configuration.
     *
     * @param simulator the selected simulator implementation
     * @param bodies the number of bodies, greater than 0
     * @param iterations the number of iterations, greater than 0
     * @param threadsNumber the number of threads for a configurable simulator, or empty for a
     *        simulator that does not allow configuring the thread count
     * @throws NullPointerException if {@code simulator} or {@code threadsNumber} is {@code null}
     * @throws IllegalArgumentException if {@code bodies} or {@code iterations} is not positive, or
     *        if the presence of {@code threadsNumber} does not match the selected simulator
     */
    public Configuration(final SimulatorTypes simulator, final int bodies, final int iterations, final Optional<Integer> threadsNumber) {
        Preconditions.checkNotNull(simulator);
        Preconditions.checkNotNull(threadsNumber);
        Preconditions.checkArgument(bodies > 0, "Bodies must be greater than 0");
        Preconditions.checkArgument(iterations > 0, "Iterations must be greater than 0");
        Preconditions.checkArgument(threadsNumber.isPresent() == simulator.isThreadNumberConfigurable());
        this.simulator = simulator;
        this.bodies = bodies;
        this.iterations = iterations;
        this.threadsNumber = threadsNumber;
    }
}
