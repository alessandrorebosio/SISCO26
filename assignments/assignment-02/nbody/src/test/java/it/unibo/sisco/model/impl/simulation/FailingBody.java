package it.unibo.sisco.model.impl.simulation;

import java.util.List;

import it.unibo.sisco.model.api.entity.Body;
import it.unibo.sisco.model.api.geometry.Point2D;
import it.unibo.sisco.model.api.geometry.Vector2D;

/**
 * Still body whose position update always fails with {@link #FAILURE}, to
 * check that a failure inside a phase reaches the thread that drives the
 * simulation.
 */
final class FailingBody implements Body {

    /**
     * The exception thrown by {@link #updatePos(double)}.
     */
    static final UnsupportedOperationException FAILURE = new UnsupportedOperationException("Failing body");

    private final int id;
    private final Point2D pos;

    FailingBody(final int id, final Point2D pos) {
        this.id = id;
        this.pos = pos;
    }

    @Override
    public int getId() {
        return this.id;
    }

    @Override
    public Point2D getPos() {
        return this.pos;
    }

    @Override
    public Vector2D getVel() {
        return Vector2D.ZERO;
    }

    @Override
    public double getMass() {
        return 1;
    }

    @Override
    public double getRadius() {
        return 0.01;
    }

    @Override
    public double getDistanceFrom(final Body b) {
        return this.pos.distanceFrom(b.getPos());
    }

    @Override
    public Vector2D computeGForceBy(final Body b) {
        return Vector2D.ZERO;
    }

    @Override
    public Vector2D computeTotalGForceBy(final List<? extends Body> bodies) {
        return Vector2D.ZERO;
    }

    @Override
    public void updateVelocity(final Vector2D acc, final double dt) {
        // The velocity never changes
    }

    @Override
    public void updatePos(final double dt) {
        throw FAILURE;
    }
}
