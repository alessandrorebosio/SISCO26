package it.unibo.sisco.model.impl.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import it.unibo.sisco.model.api.simulation.NBodySimulation;
import it.unibo.sisco.model.api.entity.Body;
import it.unibo.sisco.model.api.geometry.Point2D;
import it.unibo.sisco.model.api.geometry.Vector2D;
import it.unibo.sisco.model.impl.entity.BodySets;
import it.unibo.sisco.model.impl.entity.TestBodySets;
import it.unibo.sisco.model.impl.entity.PointMassBody;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

/**
 * Tests shared by every {@link AbstractNBodySimulation}: each subclass only
 * says how to build the simulation under test. A test that does not end within the
 * timeout is likely stuck on a synchronisation bug.
 */
@Timeout(value = 10, unit = TimeUnit.SECONDS)
abstract class AbstractNBodySimulationTest {

    private static final double DELTA = 1e-12;
    private static final double DT = 0.01;
    private static final int STEPS = 100;
    private static final int N_BODIES = 50;
    private static final long SEED = 7;

    /**
     * Builds the simulation under test.
     *
     * @param bodies the bodies of the simulation
     * @param dt     the virtual time elapsed at each step
     * @return the simulation
     */
    protected abstract AbstractNBodySimulation create(List<? extends Body> bodies, double dt);

    /**
     * Builds the simulation under test with its default time step.
     *
     * @param bodies the bodies of the simulation
     * @return the simulation
     */
    protected abstract AbstractNBodySimulation createWithDefaultTimeStep(List<? extends Body> bodies);

    @Test
    void initialStateHasNoStepsAndZeroTime() {
        try (NBodySimulation sim = create(TestBodySets.threeBodies(), DT)) {
            assertEquals(3, sim.getNumBodies());
            assertEquals(0, sim.getIteration());
            assertEquals(0, sim.getVirtualTime(), DELTA);
        }
    }

    @Test
    void defaultTimeStepIsUsed() {
        try (AbstractNBodySimulation sim = createWithDefaultTimeStep(TestBodySets.twoBodies())) {
            sim.step();
            assertEquals(AbstractNBodySimulation.DEFAULT_DT, sim.getVirtualTime(), DELTA);
        }
    }

    @Test
    void everyStepAdvancesIterationAndVirtualTime() {
        try (NBodySimulation sim = create(TestBodySets.threeBodies(), DT)) {
            for (int i = 0; i < STEPS; i++) {
                sim.step();
            }
            assertEquals(STEPS, sim.getIteration());
            assertEquals(STEPS * DT, sim.getVirtualTime(), 1e-9);
        }
    }

    @Test
    void nonPositiveTimeStepIsRejected() {
        final List<Body> bodies = TestBodySets.twoBodies();
        assertThrows(IllegalArgumentException.class, () -> create(bodies, 0));
        assertThrows(IllegalArgumentException.class, () -> create(bodies, -DT));
    }

    @Test
    void simulationWithoutBodiesCanStep() {
        try (NBodySimulation sim = create(List.of(), DT)) {
            sim.step();
            assertEquals(0, sim.getNumBodies());
            assertEquals(1, sim.getIteration());
        }
    }

    @Test
    void blocksAreAtMostTheThreadsAndCoverEveryBody() {
        try (AbstractNBodySimulation sim = create(BodySets.random(N_BODIES, SEED), DT);
                AbstractNBodySimulation few = create(TestBodySets.threeBodies(), DT);
                AbstractNBodySimulation empty = create(List.of(), DT)) {
            final List<List<Body>> blocks = sim.splitIntoBlocks(7);
            assertEquals(7, blocks.size());
            assertEquals(sim.getBodies(), blocks.stream().flatMap(List::stream).toList());
            assertEquals(3, few.splitIntoBlocks(8).size());
            assertEquals(1, empty.splitIntoBlocks(8).size());
            assertThrows(IllegalArgumentException.class, () -> sim.splitIntoBlocks(0));
        }
    }

    @Test
    void bodiesAreCopiedAndUnmodifiable() {
        final List<Body> bodies = new ArrayList<>(TestBodySets.twoBodies());
        try (NBodySimulation sim = create(bodies, DT)) {
            bodies.clear();
            assertEquals(2, sim.getNumBodies());
            assertThrows(UnsupportedOperationException.class, () -> sim.getBodies().clear());
        }
    }

    @Test
    void isolatedBodyMovesInAStraightLine() {
        final Body b = new PointMassBody(0, new Point2D(0, 0), new Vector2D(1, -2), 0.1, 1);
        try (NBodySimulation sim = create(List.of(b), DT)) {
            for (int i = 0; i < STEPS; i++) {
                sim.step();
            }
            assertEquals(STEPS * DT, b.getPos().x(), 1e-9);
            assertEquals(-2 * STEPS * DT, b.getPos().y(), 1e-9);
            assertEquals(new Vector2D(1, -2), b.getVel());
        }
    }

    @Test
    void twoEqualBodiesAttractEachOtherSymmetrically() {
        final List<Body> bodies = TestBodySets.twoBodies();
        final Body left = bodies.get(0);
        final Body right = bodies.get(1);
        final double initialDistance = left.getDistanceFrom(right);
        try (NBodySimulation sim = create(bodies, DT)) {
            for (int i = 0; i < STEPS; i++) {
                sim.step();
            }
            assertTrue(left.getDistanceFrom(right) < initialDistance);
            assertTrue(left.getVel().x() > 0);
            assertTrue(right.getVel().x() < 0);
            assertEquals(-left.getPos().x(), right.getPos().x(), DELTA);
            assertEquals(0, left.getPos().y(), DELTA);
            assertEquals(0, right.getPos().y(), DELTA);
        }
    }

    @Test
    void velocitiesAreUpdatedBeforeAnyPositionChanges() {
        /*
         * the force on the second body must be computed from the positions before the
         * step
         */
        final Body a = new PointMassBody(0, new Point2D(-0.5, 0), new Vector2D(10, 0), 0.1, 1);
        final Body b = new PointMassBody(1, new Point2D(0.5, 0), Vector2D.ZERO, 0.1, 1);
        try (NBodySimulation sim = create(List.of(a, b), DT)) {
            sim.step();
            final double expectedSpeed = 1 * 0.001 / (1.0 * 1.0) * DT;
            assertEquals(-expectedSpeed, b.getVel().x(), DELTA);
        }
    }

    @Test
    void bodiesInTheSamePositionDoNotBreakTheSimulation() {
        final Body a = new PointMassBody(0, new Point2D(0, 0), Vector2D.ZERO, 0.1, 1);
        final Body b = new PointMassBody(1, new Point2D(0, 0), Vector2D.ZERO, 0.1, 1);
        try (NBodySimulation sim = create(List.of(a, b), DT)) {
            sim.step();
            assertEquals(Vector2D.ZERO, a.getVel());
            assertEquals(Vector2D.ZERO, b.getVel());
        }
    }
}
