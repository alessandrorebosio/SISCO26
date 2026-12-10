package it.unibo.sisco.model.api.geometry;

import java.util.Objects;

/**
 * An immutable point in a 2D space. Being immutable, it can be shared among
 * threads without synchronisation.
 *
 * @author Enrico Bartocetti
 */
public final class Point2D {

    private final double x;
    private final double y;

    /**
     * @param x the x coordinate
     * @param y the y coordinate
     */
    public Point2D(final double x, final double y) {
        this.x = x;
        this.y = y;
    }

    /**
     * @return the x coordinate
     */
    public double x() {
        return this.x;
    }

    /**
     * @return the y coordinate
     */
    public double y() {
        return this.y;
    }

    /**
     * Translates this point by a vector.
     *
     * @param v the translation vector
     * @return a new point, translated by {@code v}
     */
    public Point2D sum(final Vector2D v) {
        return new Point2D(this.x + v.x(), this.y + v.y());
    }

    /**
     * Computes the euclidean distance from another point.
     *
     * @param other the other point
     * @return the distance between the two points
     */
    public double distanceFrom(final Point2D other) {
        final double dx = this.x - other.x();
        final double dy = this.y - other.y();
        return Math.sqrt(dx * dx + dy * dy);
    }

    @Override
    public boolean equals(final Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Point2D)) {
            return false;
        }
        final Point2D other = (Point2D) o;
        return Double.compare(this.x, other.x) == 0 && Double.compare(this.y, other.y) == 0;
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.x, this.y);
    }

    @Override
    public String toString() {
        return "Point2D[x=" + this.x + ", y=" + this.y + "]";
    }
}