package it.unibo.sisco.controller.api;

import java.util.Objects;
import java.util.Optional;

import it.unibo.sisco.model.api.simulation.SimulatorTypes;

/**
 * Configuration of a simulation, as chosen by the user.
 *
 * @author Enrico Bartocetti
 */
public final class Configuration {

    private static final int DEFAULT_BODIES = 5000;
    private static final int DEFAULT_ITERATIONS = 100;
    private static final int DEFAULT_THREADS = Runtime.getRuntime().availableProcessors() + 1;

    private final SimulatorTypes simulator;
    private final int bodies;
    private final int iterations;
    private final Optional<Integer> threadsNumber;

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
     * @param simulator the selected simulator implementation
     * @param bodies the number of bodies, greater than 0
     * @param iterations the number of iterations, greater than 0
     */
    public Configuration(final SimulatorTypes simulator, final int bodies, final int iterations) {
        this(simulator, bodies, iterations,
            simulator.isThreadNumberConfigurable() ? Optional.of(DEFAULT_THREADS) : Optional.empty());
    }

    /**
     * Creates a simulation configuration.
     *
     * @param simulator the selected simulator implementation
     * @param bodies the number of bodies, greater than 0
     * @param iterations the number of iterations, greater than 0
     * @param threadsNumber the configured thread count; it must be present exactly when the selected
     *        simulator allows configuring the thread count
     */
    public Configuration(
        final SimulatorTypes simulator, final int bodies, final int iterations, final Optional<Integer> threadsNumber
    ) {
        Objects.requireNonNull(simulator);
        Objects.requireNonNull(threadsNumber);
        if (bodies <= 0) {
            throw new IllegalArgumentException("Bodies must be greater than 0");
        }
        if (iterations <= 0) {
            throw new IllegalArgumentException("Iterations must be greater than 0");
        }
        if (threadsNumber.isPresent() != simulator.isThreadNumberConfigurable()) {
            throw new IllegalArgumentException("Thread number does not match the simulator");
        }

        this.simulator = simulator;
        this.bodies = bodies;
        this.iterations = iterations;
        this.threadsNumber = threadsNumber;
    }

    /**
     * @return the selected simulator implementation
     */
    public SimulatorTypes simulator() {
        return this.simulator;
    }

    /**
     * @return the number of bodies
     */
    public int bodies() {
        return this.bodies;
    }

    /**
     * @return the number of iterations
     */
    public int iterations() {
        return this.iterations;
    }

    /**
     * @return the configured thread count, if any
     */
    public Optional<Integer> threadsNumber() {
        return this.threadsNumber;
    }
}