package it.unibo.sisco.model.impl.simulation;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.BrokenBarrierException;

import it.unibo.sisco.model.api.concurrency.Barrier;
import it.unibo.sisco.model.api.concurrency.Worker;
import it.unibo.sisco.model.api.entity.Body;
import it.unibo.sisco.model.impl.concurrency.BodyWorker;
import it.unibo.sisco.model.impl.concurrency.MonitorBarrier;

/**
 * Thread-based implementation of the N-body simulation using Java platform
 * threads and a custom monitor barrier: the bodies are split into contiguous
 * blocks of almost the same size, one for each {@link BodyWorker}.
 *
 * <p>
 * The workers are started when the simulation is built and live as long as the
 * JVM. At every step the thread that calls {@link #step()} only waits on the
 * step barrier with them: it starts the step and waits for its end, without
 * updating any body. The two phases are separated by a second barrier shared
 * only by the workers, so the driving thread is not woken up between them.
 */
public final class ThreadNBodySimulation extends AbstractNBodySimulation {

    private final Barrier stepBarrier;
    private final List<Worker> workers;

    /**
     * Builds a simulation over a set of bodies, with the given time step, and
     * starts its workers, each on its own thread. At most {@code numThreads}
     * threads are created: if there are fewer bodies than threads, one thread is
     * created for each body.
     *
     * @param bodies     the bodies of the simulation
     * @param dt         the virtual time elapsed at each step
     * @param numThreads the maximum number of threads
     * @throws IllegalArgumentException if {@code dt} or {@code numThreads} is not
     *                                  positive
     */
    public ThreadNBodySimulation(final List<? extends Body> bodies, final double dt, final int numThreads) {
        super(bodies, dt);
        if (numThreads < 1) {
            throw new IllegalArgumentException("The number of threads must be positive: " + numThreads);
        }
        final int n = this.getNumBodies();
        final int k = Math.max(1, Math.min(n, numThreads));
        this.stepBarrier = new MonitorBarrier(k + 1);
        final Barrier phaseBarrier = new MonitorBarrier(k);
        final List<Worker> created = new ArrayList<>(k);
        for (int i = 0; i < k; i++) {
            created.add(new BodyWorker("BodyWorker-" + i, this.getBodies().subList(i * n / k, (i + 1) * n / k),
                    this.stepBarrier, phaseBarrier, this::updateVelocity, this::updatePosition));
        }
        this.workers = List.copyOf(created);
        this.workers.forEach(Worker::start);
    }

    /**
     * Builds a simulation over a set of bodies, with the default time step.
     *
     * @param bodies     the bodies of the simulation
     * @param numThreads the maximum number of threads
     * @throws IllegalArgumentException if {@code numThreads} is not positive
     */
    public ThreadNBodySimulation(final List<? extends Body> bodies, final int numThreads) {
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
            throw new IllegalStateException("Simulation barrier broken", e);
        }
    }
}
