package it.unibo.sisco.model.api.simulation;

/**
 * Available implementations for running an N-body simulation. Parallel
 * implementations allow the number of threads to be configured.
 *
 * @author Enrico Bartocetti
 */
public enum SimulatorTypes {
    /**
     * Runs the simulation sequentially.
     */
    SEQUENTIAL("Sequential", false),
    /**
     * Runs the simulation using a configurable number of dedicated system threads.
     */
    SYSTEM_THREAD("System thread", true),
    /**
     * Runs the simulation using a configurable number of threads in the Java
     * Executor Framework.
     */
    EXECUTORS("Executor framework", true);

    private final String label;
    private final boolean configurableThreadNumber;

    SimulatorTypes(final String label, final boolean configurableThreadNumber) {
        this.label = label;
        this.configurableThreadNumber = configurableThreadNumber;
    }

    @Override
    public String toString() {
        return this.label;
    }

    /**
     * Indicates whether this simulator allows its thread count to be configured.
     *
     * @return {@code true} if the thread count can be configured, {@code false}
     *         otherwise
     */
    public boolean isThreadNumberConfigurable() {
        return this.configurableThreadNumber;
    }
}
