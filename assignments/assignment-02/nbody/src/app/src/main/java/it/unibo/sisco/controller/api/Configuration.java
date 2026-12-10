package it.unibo.sisco.controller.api;

import java.util.Optional;

import com.google.common.base.Preconditions;

import it.unibo.sisco.model.api.simulation.SimulatorTypes;

/**
 * Configuration of a simulation, as chosen by the user.
 *
 * @author Enrico Bartocetti
 * @param simulator     the selected simulator implementation
 * @param bodies        the number of bodies, greater than 0
 * @param iterations    the number of iterations, greater than 0
 * @param threadsNumber the configured thread count; it must be present exactly
 *                      when the selected
 *                      simulator allows configuring the thread count
 */
public record Configuration(SimulatorTypes simulator, int bodies, int iterations, Optional<Integer> threadsNumber) {

    private static final int DEFAULT_BODIES = 5000;
    private static final int DEFAULT_ITERATIONS = 100;
    private static final int DEFAULT_THREADS = Runtime.getRuntime().availableProcessors() + 1;

    /**
     * Creates the default configuration: sequential simulator, 5000 bodies and
     * 100 iterations.
     */
    public Configuration() {
        this(SimulatorTypes.SEQUENTIAL);
    }

    /**
     * Creates a configuration of the given simulator with the default values:
     * 5000 bodies, 100 iterations and, if the simulator allows it, one thread more
     * than the available processors.
     *
     * @param simulator the selected simulator implementation
     */
    public Configuration(final SimulatorTypes simulator) {
        this(simulator, DEFAULT_BODIES, DEFAULT_ITERATIONS);
    }

    /**
     * Creates a configuration with the default thread count, one more than the
     * available processors, if the simulator allows configuring it.
     *
     * @param simulator  the selected simulator implementation
     * @param bodies     the number of bodies, greater than 0
     * @param iterations the number of iterations, greater than 0
     */
    public Configuration(final SimulatorTypes simulator, final int bodies, final int iterations) {
        this(simulator, bodies, iterations,
                simulator.isThreadNumberConfigurable() ? Optional.of(DEFAULT_THREADS) : Optional.empty());
    }

    /**
     * Creates a simulation configuration.
     *
     * @param simulator     the selected simulator implementation
     * @param bodies        the number of bodies, greater than 0
     * @param iterations    the number of iterations, greater than 0
     * @param threadsNumber the configured thread count; it must be present exactly
     *                      when the selected
     *                      simulator allows configuring the thread count
     * @throws NullPointerException     if {@code simulator} or
     *                                  {@code threadsNumber} is {@code null}
     * @throws IllegalArgumentException if {@code bodies} or {@code iterations} is
     *                                  not positive, if
     *                                  the presence of {@code threadsNumber} does
     *                                  not match the selected simulator, or if the
     *                                  thread count is not positive
     */
    public Configuration(
            final SimulatorTypes simulator, final int bodies, final int iterations,
            final Optional<Integer> threadsNumber) {
        Preconditions.checkNotNull(simulator);
        Preconditions.checkNotNull(threadsNumber);
        Preconditions.checkArgument(bodies > 0, "Bodies must be greater than 0");
        Preconditions.checkArgument(iterations > 0, "Iterations must be greater than 0");
        Preconditions.checkArgument(
                threadsNumber.isPresent() == simulator.isThreadNumberConfigurable(),
                "The thread count must be given exactly when the simulator %s allows it", simulator);
        Preconditions.checkArgument(
                threadsNumber.map(n -> n > 0).orElse(true),
                "The thread count must be greater than 0: %s", threadsNumber);

        this.simulator = simulator;
        this.bodies = bodies;
        this.iterations = iterations;
        this.threadsNumber = threadsNumber;
    }
}
