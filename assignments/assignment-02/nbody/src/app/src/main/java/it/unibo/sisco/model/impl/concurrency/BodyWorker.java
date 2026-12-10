package it.unibo.sisco.model.impl.concurrency;

import java.util.List;
import java.util.concurrent.BrokenBarrierException;
import java.util.function.Consumer;

import com.google.common.base.Preconditions;

import it.unibo.sisco.model.api.concurrency.Barrier;
import it.unibo.sisco.model.api.concurrency.Worker;
import it.unibo.sisco.model.api.entity.Body;

/**
 * {@link Worker} that runs the two phases of every step on a block of bodies,
 * on its own daemon thread.
 *
 * <p>
 * The step barrier, shared with the thread that drives the simulation, marks
 * the start and the end of a step; the phase barrier, shared only by the
 * workers, separates the two phases. Whatever makes the worker leave its loop
 * ({@link #stop()}, a broken barrier or an exception thrown by a phase), it
 * breaks both barriers, so no other thread waits for it forever. An exception
 * is reported before the barriers are broken, so the threads they release
 * already see it.
 *
 * @author Alessandro Rebosio
 */
public final class BodyWorker implements Worker {

    private final List<Body> bodies;
    private final Barrier stepBarrier;
    private final Barrier phaseBarrier;
    private final Consumer<Body> updateVelocity;
    private final Consumer<Body> updatePosition;
    private final Consumer<Throwable> onFailure;
    private final Thread thread;

    /**
     * Builds a worker for a block of bodies, without starting its thread.
     *
     * @param name           the name of the thread
     * @param bodies         the bodies this worker updates, and only them
     * @param stepBarrier    the barrier for the start and the end of a step
     * @param phaseBarrier   the barrier between the two phases
     * @param updateVelocity the first phase of a step on a body
     * @param updatePosition the second phase of a step on a body
     * @param onFailure      what to do with an exception thrown by a phase
     * @throws NullPointerException if any argument is {@code null}
     */
    public BodyWorker(final String name, final List<Body> bodies, final Barrier stepBarrier,
            final Barrier phaseBarrier, final Consumer<Body> updateVelocity,
            final Consumer<Body> updatePosition, final Consumer<Throwable> onFailure) {
        this.bodies = List.copyOf(bodies);
        this.stepBarrier = Preconditions.checkNotNull(stepBarrier);
        this.phaseBarrier = Preconditions.checkNotNull(phaseBarrier);
        this.updateVelocity = Preconditions.checkNotNull(updateVelocity);
        this.updatePosition = Preconditions.checkNotNull(updatePosition);
        this.onFailure = Preconditions.checkNotNull(onFailure);
        // a phase that throws ends the thread: the handler takes its place
        this.thread = Thread.ofPlatform()
                .name(Preconditions.checkNotNull(name))
                .daemon()
                .uncaughtExceptionHandler((t, e) -> this.fail(e))
                .unstarted(this::work);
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
        }
        this.breakBarriers();
    }

    private void fail(final Throwable cause) {
        this.onFailure.accept(cause);
        this.breakBarriers();
    }

    /**
     * This worker no longer takes part in the steps: nobody must wait for it, on
     * either barrier.
     */
    private void breakBarriers() {
        this.stepBarrier.breakBarrier();
        this.phaseBarrier.breakBarrier();
    }
}
