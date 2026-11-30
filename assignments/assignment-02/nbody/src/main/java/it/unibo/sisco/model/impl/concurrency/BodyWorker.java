package it.unibo.sisco.model.impl.concurrency;

import java.util.List;
import java.util.concurrent.BrokenBarrierException;
import java.util.function.Consumer;

import it.unibo.sisco.model.api.concurrency.Barrier;
import it.unibo.sisco.model.api.concurrency.Worker;
import it.unibo.sisco.model.api.entity.Body;

/**
 * {@link Worker} that runs the two phases of every step on a block of bodies,
 * on its own platform thread.
 *
 * <p>
 * It uses two barriers: the step barrier, shared with the other workers and the
 * thread that drives the simulation, marks the start and the end of a step; the
 * phase barrier, shared only with the other workers, separates the two phases.
 * At every step it:
 *
 * <ol>
 * <li>waits on the step barrier for the step to start;</li>
 * <li>runs {@code updateVelocity} on every body of the block;</li>
 * <li>waits on the phase barrier until every velocity is updated;</li>
 * <li>runs {@code updatePosition} on every body of the block;</li>
 * <li>waits on the step barrier to signal the end of the step.</li>
 * </ol>
 *
 * <p>
 * The operations are given by the simulation, so the worker knows only when to
 * run them, not what they do. Its thread is a daemon, so it never keeps the
 * JVM alive. Whatever makes the worker leave the loop (a call to
 * {@link #stop()}, an error in a phase or a broken barrier), it breaks both
 * barriers, so no other thread waits for it forever.
 */
public final class BodyWorker implements Worker {

    private final List<Body> bodies;
    private final Barrier stepBarrier;
    private final Barrier phaseBarrier;
    private final Consumer<Body> updateVelocity;
    private final Consumer<Body> updatePosition;
    private final Thread thread;

    /**
     * Builds a worker for a block of bodies. Its thread is created but not
     * started.
     *
     * @param name           the name of the thread
     * @param bodies         the bodies this worker updates, and only them
     * @param stepBarrier    the barrier shared with the other workers and the
     *                       thread that drives the simulation, for the start and
     *                       the end of a step
     * @param phaseBarrier   the barrier shared only with the other workers,
     *                       between the two phases
     * @param updateVelocity the first phase of a step on a body
     * @param updatePosition the second phase of a step on a body
     */
    public BodyWorker(final String name, final List<Body> bodies, final Barrier stepBarrier,
            final Barrier phaseBarrier, final Consumer<Body> updateVelocity,
            final Consumer<Body> updatePosition) {
        this.bodies = List.copyOf(bodies);
        this.stepBarrier = stepBarrier;
        this.phaseBarrier = phaseBarrier;
        this.updateVelocity = updateVelocity;
        this.updatePosition = updatePosition;
        this.thread = Thread.ofPlatform().name(name).daemon().unstarted(this::work);
    }

    @Override
    public void start() {
        this.thread.start();
    }

    @Override
    public void stop() {
        this.thread.interrupt();
    }

    private void work() {
        try {
            while (!Thread.currentThread().isInterrupted()) {
                this.stepBarrier.await();
                this.bodies.forEach(this.updateVelocity);
                this.phaseBarrier.await();
                this.bodies.forEach(this.updatePosition);
                this.stepBarrier.await();
            }
        } catch (final InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (final BrokenBarrierException ignored) {
            // Another worker has stopped or failed
        } finally {
            // This worker no longer takes part in the steps: nobody must wait for
            // it, on either barrier
            this.stepBarrier.breakBarrier();
            this.phaseBarrier.breakBarrier();
        }
    }
}
