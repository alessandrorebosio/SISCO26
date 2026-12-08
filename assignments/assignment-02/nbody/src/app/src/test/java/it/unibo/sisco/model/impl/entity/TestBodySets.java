package it.unibo.sisco.model.impl.entity;

import it.unibo.sisco.model.api.entity.Body;
import it.unibo.sisco.model.api.geometry.Point2D;
import it.unibo.sisco.model.api.geometry.Vector2D;

import java.util.List;

/**
 * Small, fixed body sets used by the tests.
 */
public final class TestBodySets {

    private static final double RADIUS = 0.01;

    private TestBodySets() {
    }

    /**
     * Builds a set of two still bodies with the same mass, on the x axis.
     *
     * @return the body set
     */
    public static List<Body> twoBodies() {
        return List.of(
                new PointMassBody(0, new Point2D(-0.3, 0), Vector2D.ZERO, RADIUS, 1),
                new PointMassBody(1, new Point2D(0.3, 0), Vector2D.ZERO, RADIUS, 1));
    }

    /**
     * Builds a set of three bodies: a heavy one in the centre and two lighter ones
     * orbiting it.
     *
     * @return the body set
     */
    public static List<Body> threeBodies() {
        return List.of(
                new PointMassBody(0, new Point2D(0, 0), Vector2D.ZERO, RADIUS, 20),
                new PointMassBody(1, new Point2D(0.3, 0), new Vector2D(0, 0.25), RADIUS, 1),
                new PointMassBody(2, new Point2D(-0.5, 0), new Vector2D(0, -0.15), RADIUS, 1));
    }
}
