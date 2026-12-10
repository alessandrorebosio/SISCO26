package it.unibo.sisco.model.impl.simulation;

import java.util.List;
import java.util.concurrent.BrokenBarrierException;
import java.util.stream.IntStream;

import it.unibo.sisco.model.api.concurrency.Barrier;
import it.unibo.sisco.model.api.concurrency.Worker;
import it.unibo.sisco.model.api.entity.Body;
import it.unibo.sisco.model.impl.concurrency.BodyWorker;
import it.unibo.sisco.model.impl.concurrency.MonitorBarrier;

/**
 * Thread-based implementation of the N-body simulation using Java platform
 * threads and a custom monitor barrier: one {@link BodyWorker} for each block
 * of bodies.
 *
 * <p>
 * The workers are started when the simulation is built and live until it is
 * closed. At every step the thread that calls {@link #step()} only waits on the
 * step barrier with them: it starts the step and waits for its end, without
 * updating any body. The two phases are separated by a second barrier shared
 * only by the workers, so the driving thread is not woken up between them.
 *
 * @author Matteo Monari
 */
public final class ThreadNBodySimulation extends AbstractNBodySimulation {

    private final Barrier stepBarrier;
    private final List<Worker> workers;

    /**
     * Builds a simulation over a set of bodies, with the given time step, and
     * starts its workers, each on its own thread. At most {@code numThreads}
     * threads are created: if there are fewer bodies than threads, one thread is
     * created for each body, or one thread if the body list is empty.
     *
     * @param bodies     the bodies of the simulation
     * @param dt         the virtual time elapsed at each step
     * @param numThreads the maximum number of threads
     * @throws IllegalArgumentException if {@code dt} or {@code numThreads} is not
     *                                  positive
     */
    public ThreadNBodySimulation(final List<Body> bodies, final double dt, final int numThreads) {
        super(bodies, dt);
        final List<List<Body>> blocks = this.splitIntoBlocks(numThreads);
        this.stepBarrier = new MonitorBarrier(blocks.size() + 1);
        final Barrier phaseBarrier = new MonitorBarrier(blocks.size());
        this.workers = IntStream.range(0, blocks.size())
            .<Worker>mapToObj(i -> new BodyWorker(
                "BodyWorker-" + i,
                blocks.get(i),
                this.stepBarrier,
                phaseBarrier,
                this::updateVelocity,
                this::updatePosition,
                this::recordFailure)
            ).toList();
        this.workers.forEach(Worker::start);
    }

    /**
     * Builds a simulation over a set of bodies, with the default time step.
     *
     * @param bodies     the bodies of the simulation
     * @param numThreads the maximum number of threads
     * @throws IllegalArgumentException if {@code numThreads} is not positive
     */
    public ThreadNBodySimulation(final List<Body> bodies, final int numThreads) {
        this(bodies, DEFAULT_DT, numThreads);
    }

    /**
     * Stops every worker: a step started after this call fails with an
     * {@link IllegalStateException}.
     */
    @Override
    public void close() {
        this.workers.forEach(Worker::stop);
    }

    @Override
    protected void computeStep() {
        try {
            // start the step, then wait for its end
            this.stepBarrier.await();
            this.stepBarrier.await();
        } catch (final InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Simulation step interrupted", e);
        } catch (final BrokenBarrierException e) {
            // a worker failed, and has already recorded why, or the simulation is closed
            this.recordFailure(e);
        }
    }
}
