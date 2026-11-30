package it.unibo.sisco.model.impl.simulation;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.function.Consumer;

import it.unibo.sisco.model.api.entity.Body;

/**
 * N-body simulation that runs each phase of a step as a set of tasks, one for
 * each block of bodies, on a fixed pool of executor threads.
 *
 * <p>
 * The pool is created with the simulation and shut down when it is closed. The
 * thread that calls {@link #step()} submits the tasks of a phase and waits on a
 * {@link CountDownLatch} until all of them are complete, so no position is
 * modified before every velocity has been updated. A task that throws ends its
 * thread: the handler of the thread records the exception and only then counts
 * the task down, so the step fails with that cause.
 */
public final class ExecutorsNBodySimulation extends AbstractNBodySimulation {

    private final List<List<Body>> blocks;
    private final ExecutorService pool;
    private volatile CountDownLatch phaseDone;

    /**
     * Builds an executor-based simulation over a set of bodies. At most
     * {@code numThreads} threads are created: if there are fewer bodies than
     * threads, one thread is created for each body.
     *
     * @param bodies     the bodies of the simulation
     * @param dt         the virtual time elapsed at each step
     * @param numThreads the maximum number of threads of the pool
     * @throws IllegalArgumentException if {@code dt} or {@code numThreads} is not
     *                                  positive
     */
    public ExecutorsNBodySimulation(final List<? extends Body> bodies, final double dt, final int numThreads) {
        super(bodies, dt);
        this.blocks = this.splitIntoBlocks(numThreads);
        this.pool = Executors.newFixedThreadPool(
            this.blocks.size(),
            Thread.ofPlatform()
                .name("NBodyExecutor-", 0)
                .daemon()
                .uncaughtExceptionHandler((t, e) -> this.taskFailed(e))
                .factory()
        );
    }

    /**
     * Builds an executor-based simulation using the default time step.
     *
     * @param bodies     the bodies of the simulation
     * @param numThreads the maximum number of threads of the pool
     * @throws IllegalArgumentException if {@code numThreads} is not positive
     */
    public ExecutorsNBodySimulation(final List<? extends Body> bodies, final int numThreads) {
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
     * Runs a phase on every block, one task for each block, and waits until all
     * the tasks are complete.
     *
     * @param phase the phase to run on every body
     */
    private void runPhase(final Consumer<Body> phase) {
        final CountDownLatch done = new CountDownLatch(this.blocks.size());
        this.phaseDone = done;
        try {
            for (final List<Body> block : this.blocks) {
                this.pool.execute(() -> {
                    block.forEach(phase);
                    done.countDown();
                });
            }
            done.await();
        } catch (final InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Simulation step interrupted", e);
        } catch (final RejectedExecutionException e) {
            throw new IllegalStateException("The simulation is closed", e);
        }
    }

    private void taskFailed(final Throwable cause) {
        this.recordFailure(cause);
        this.phaseDone.countDown();
    }
}
