package it.unibo.sisco.model.impl.simulation;

import java.util.List;

import it.unibo.sisco.model.api.entity.Body;

/**
 * Sequential implementation of the N-body simulation: both phases of a step run
 * in the calling thread, one body after the other.
 *
 * @author Alesandro Rebosio
 */
public final class SequentialNBodySimulation extends AbstractNBodySimulation {

    /**
     * Builds a simulation over a set of bodies.
     *
     * @param bodies the bodies of the simulation
     * @param dt     the virtual time elapsed at each step
     * @throws IllegalArgumentException if {@code dt} is not positive
     */
    public SequentialNBodySimulation(final List<Body> bodies, final double dt) {
        super(bodies, dt);
    }

    /**
     * Builds a simulation over a set of bodies, with the default time step.
     *
     * @param bodies the bodies of the simulation
     */
    public SequentialNBodySimulation(final List<Body> bodies) {
        this(bodies, DEFAULT_DT);
    }

    @Override
    protected void computeStep() {
        this.getBodies().forEach(this::updateVelocity);
        this.getBodies().forEach(this::updatePosition);
    }
}
