package it.unibo.sisco.model.impl.simulation;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import it.unibo.sisco.model.api.entity.Body;

/**
 * N-body simulation that computes each phase with a pool of executor threads.
 *
 * <p>Velocity and position updates are performed in separate phases so that no position
 * is modified before every velocity has been updated.
 */
public class ExecutorsNBodySimulation extends AbstractNBodySimulation {

    private final int threadNumber;

    /**
     * Builds an executor-based simulation over a set of bodies.
     *
     * @param bodies     the bodies of the simulation
     * @param dt         the virtual time elapsed at each step
     * @param numThreads the number of threads of the pool
     * @throws IllegalArgumentException if {@code dt} or {@code numThreads} is not
     *                                  positive
     */
    public ExecutorsNBodySimulation(final List<? extends Body> bodies, final double dt, final int numThreads) {
        super(bodies, dt);
        if (numThreads < 1) {
            throw new IllegalArgumentException("The number of threads must be positive: " + numThreads);
        }
        this.threadNumber = numThreads;
    }

    /**
     * Builds an executor-based simulation using the default time step.
     *
     * @param bodies     the bodies of the simulation
     * @param numThreads the number of threads of the pool
     * @throws IllegalArgumentException if {@code numThreads} is not positive
     */
    public ExecutorsNBodySimulation(final List<? extends Body> bodies, final int numThreads) {
        this(bodies, DEFAULT_DT, numThreads);
    }

    @Override
    protected void computeStep() {
        try (
            final ExecutorService execVel = Executors.newFixedThreadPool(this.threadNumber);
            final ExecutorService execPos = Executors.newFixedThreadPool(this.threadNumber);
        ) {
            this.getBodies().forEach(b ->
                execVel.submit(() -> this.updateVelocity(b))
            );
            execVel.shutdown();
            execVel.awaitTermination(Long.MAX_VALUE, TimeUnit.SECONDS);

            this.getBodies().forEach(b ->
                execPos.submit(() -> this.updatePosition(b))
            );
            execPos.shutdown();
            execPos.awaitTermination(Long.MAX_VALUE, TimeUnit.SECONDS);
        } catch (final InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Simulation interrupted", e);
        } catch (final Exception e) {
            throw new IllegalStateException("Error during simulation", e);
        }
    }
}
