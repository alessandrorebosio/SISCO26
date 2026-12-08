package it.unibo.sisco.model.impl.simulation;

import it.unibo.sisco.model.api.entity.Body;
import it.unibo.sisco.model.api.simulation.NBodySimulation;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * Skeleton of an {@link NBodySimulation}: subclasses decide how to run the two
 * phases of a step, {@link #updateVelocity(Body)} and then
 * {@link #updatePosition(Body)} on every body.
 *
 * <p>
 * Concurrent subclasses report with {@link #recordFailure(Throwable)} what goes
 * wrong on their threads: {@link #step()} then throws an
 * {@link IllegalStateException} with that cause, in this step and in every
 * following one.
 *
 * @author Alessandro Rebosio
 */
public abstract class AbstractNBodySimulation implements NBodySimulation {

    /**
     * Default virtual time elapsed at each step.
     */
    protected static final double DEFAULT_DT = 0.001;

    private final List<Body> bodies;
    private final double dt;
    private final Object lock = new Object();
    private Throwable failure;
    private long iteration;

    /**
     * Builds a simulation over a set of bodies.
     *
     * @param bodies the bodies of the simulation
     * @param dt     the virtual time elapsed at each step
     */
    protected AbstractNBodySimulation(final List<Body> bodies, final double dt) {
        this.bodies = List.copyOf(bodies);
        this.dt = dt;
    }

    @Override
    public final void step() {
        this.computeStep();
        final Throwable failureCause;
        synchronized (this.lock) {
            failureCause = this.failure;
            if (failureCause == null) {
                this.iteration++;
            }
        }
        if (failureCause != null) {
            throw new IllegalStateException("The simulation step failed", failureCause);
        }
    }

    /**
     * Runs both phases on every body, returning when the step is complete.
     */
    protected abstract void computeStep();

    /**
     * First phase of a step: updates the velocity of a body from the positions of
     * all the bodies.
     *
     * @param b the body to update
     */
    protected final void updateVelocity(final Body b) {
        b.updateVelocity(b.computeTotalGForceBy(this.bodies).scalarMul(1.0 / b.getMass()), this.dt);
    }

    /**
     * Second phase of a step: updates the position of a body from its velocity.
     *
     * @param b the body to update
     */
    protected final void updatePosition(final Body b) {
        b.updatePos(this.dt);
    }

    /**
     * Splits the bodies into contiguous blocks of almost the same size, so that
     * every body is updated by a single thread.
     *
     * @param numThreads the maximum number of blocks
     * @return at least one block; together, the blocks contain every body in order
     */
    protected final List<List<Body>> splitIntoBlocks(final int numThreads) {
        final int n = this.bodies.size();
        final int k = Math.max(1, Math.min(n, numThreads));

        return IntStream.range(0, k)
            .mapToObj(i -> this.bodies.subList(i * n / k, (i + 1) * n / k))
            .collect(Collectors.toList());
    }

    @Override
    public final List<Body> getBodies() {
        return this.bodies;
    }

    @Override
    public final int getNumBodies() {
        return this.bodies.size();
    }

    @Override
    public final double getVirtualTime() {
        return this.getIteration() * this.dt;
    }

    @Override
    public final long getIteration() {
        synchronized (this.lock) {
            return this.iteration;
        }
    }

    @Override
    public final long getTotalComputeNanos() {
        synchronized (this.lock) {
            return 0;
        }
    }

    /**
     * Does nothing: subclasses that use threads release them here.
     */
    @Override
    public void close() {
        // No resources to release by default
    }

    /**
     * Records what made the current step fail on another thread; only the first
     * cause is kept. It must be called before the thread that drives the
     * simulation is released, so that {@link #step()} sees it.
     *
     * @param cause what made the step fail
     */
        protected final void recordFailure(final Throwable cause) {
        synchronized (this.lock) {
            if (this.failure == null) {
                this.failure = cause;
            }
        }
    }
}
