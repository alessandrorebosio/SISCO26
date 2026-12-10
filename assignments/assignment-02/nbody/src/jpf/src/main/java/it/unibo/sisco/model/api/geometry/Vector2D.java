package it.unibo.sisco.model.api.geometry;

import java.util.Objects;

/**
 * An immutable vector in a 2D space. Every operation returns a new vector, so
 * instances can be shared among threads without synchronisation.
 *
 * @author Enrico Bartocetti
 */
public final class Vector2D {

    /**
     * The null vector.
     */
    public static final Vector2D ZERO = new Vector2D(0, 0);

    private final double x;
    private final double y;

    /**
     * @param x the x component
     * @param y the y component
     */
    public Vector2D(final double x, final double y) {
        this.x = x;
        this.y = y;
    }

    /**
     * @return the x component
     */
    public double x() {
        return this.x;
    }

    /**
     * @return the y component
     */
    public double y() {
        return this.y;
    }

    /**
     * Builds the vector that goes from one point to another.
     *
     * @param from the starting point
     * @param to   the ending point
     * @return the vector from {@code from} to {@code to}
     */
    public static Vector2D between(final Point2D from, final Point2D to) {
        return new Vector2D(to.x() - from.x(), to.y() - from.y());
    }

    /**
     * Sums another vector to this one.
     *
     * @param v the vector to add
     * @return the sum of the two vectors
     */
    public Vector2D sum(final Vector2D v) {
        return new Vector2D(this.x + v.x(), this.y + v.y());
    }

    /**
     * Multiplies this vector by a scalar.
     *
     * @param k the scalar
     * @return the scaled vector
     */
    public Vector2D scalarMul(final double k) {
        return new Vector2D(this.x * k, this.y * k);
    }

    /**
     * Computes the module of this vector.
     *
     * @return the module of the vector
     */
    public double module() {
        return Math.sqrt(this.x * this.x + this.y * this.y);
    }

    /**
     * Computes the unit vector with the same direction of this one, that is a
     * vector with module {@code 1}.
     *
     * @return the normalized vector
     * @throws ArithmeticException if this vector is the null vector, which has no
     *                             direction
     */
    public Vector2D normalize() {
        final double mod = this.module();
        if (mod > 0) {
            return new Vector2D(this.x / mod, this.y / mod);
        }
        throw new ArithmeticException("The null vector cannot be normalized");
    }

    @Override
    public boolean equals(final Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Vector2D)) {
            return false;
        }
        final Vector2D other = (Vector2D) o;
        return Double.compare(this.x, other.x) == 0 && Double.compare(this.y, other.y) == 0;
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.x, this.y);
    }

    @Override
    public String toString() {
        return "Vector2D[x=" + this.x + ", y=" + this.y + "]";
    }
}