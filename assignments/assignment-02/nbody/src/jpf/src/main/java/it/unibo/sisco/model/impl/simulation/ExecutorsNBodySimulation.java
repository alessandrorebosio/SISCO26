package it.unibo.sisco.model.impl.simulation;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import java.util.stream.Collectors;

import it.unibo.sisco.model.api.entity.Body;

/**
 * N-body simulation that runs each phase of a step as a set of tasks, one for
 * each body, on a fixed pool of executor threads.
 *
 * <p>
 * The pool is created with the simulation and shut down when it is closed. The
 * thread that calls {@link #step()} submits all tasks of a phase and waits for
 * them to complete before starting the next phase, so no position is modified
 * before every velocity has been updated.
 *
 * @author Enrico Bartocetti
 */
public final class ExecutorsNBodySimulation extends AbstractNBodySimulation {

    private final ExecutorService pool;

    /**
     * Builds an executor-based simulation over a set of bodies. At most
     * {@code numThreads} threads are created: if there are fewer bodies than
     * threads, one thread is created for each body.
     *
     * @param bodies     the bodies of the simulation
     * @param dt         the virtual time elapsed at each step
     * @param numThreads the maximum number of threads of the pool
     * @throws IllegalArgumentException if {@code numThreads} is not positive
     */
    public ExecutorsNBodySimulation(final List<Body> bodies, final double dt, final int numThreads) {
        super(bodies, dt);

        final AtomicInteger threadCounter = new AtomicInteger();
        this.pool = Executors.newFixedThreadPool(
            numThreads,
            runnable -> {
                final Thread t = new Thread(runnable, "NBodyExecutor-" + threadCounter.getAndIncrement());
                t.setDaemon(true);
                return t;
            }
        );
    }

    /**
     * Builds an executor-based simulation using the default time step.
     *
     * @param bodies     the bodies of the simulation
     * @param numThreads the maximum number of threads of the pool
     * @throws IllegalArgumentException if {@code numThreads} is not positive
     */
    public ExecutorsNBodySimulation(final List<Body> bodies, final int numThreads) {
        this(bodies, DEFAULT_DT, numThreads);
    }

    /**
     * Shuts the pool down: a step started after this call fails with an
     * {@link IllegalStateException}.
     */
    @Override
    public void close() {
        this.pool.shutdownNow();
    }

    @Override
    protected void computeStep() {
        this.runPhase(this::updateVelocity);
        this.runPhase(this::updatePosition);
    }

    /**
     * Runs a phase on every body, one task for each body, and waits until all
     * the tasks are complete.
     *
     * @param phase the phase to run on every body
     */
    private void runPhase(final Consumer<Body> phase) {
        try {
            this.pool.invokeAll(
                this.getBodies()
                    .stream()
                    .map(b -> Executors.callable(() -> phase.accept(b)))
                    .collect(Collectors.toList())
            );
        } catch (final InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Simulation step interrupted", e);
        } catch (final RejectedExecutionException e) {
            throw new IllegalStateException("The simulation is closed", e);
        }
    }
}
