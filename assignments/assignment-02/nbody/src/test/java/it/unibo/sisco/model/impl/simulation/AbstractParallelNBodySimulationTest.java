package it.unibo.sisco.model.impl.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import it.unibo.sisco.model.api.entity.Body;
import it.unibo.sisco.model.api.geometry.Point2D;
import it.unibo.sisco.model.api.simulation.NBodySimulation;
import it.unibo.sisco.model.impl.entity.BodySets;
import it.unibo.sisco.model.impl.entity.TestBodySets;

/**
 * Tests shared by the concurrent simulations, on top of the ones of every
 * simulation: each subclass says how to build the simulation with a given
 * number of threads and how its threads are named.
 */
abstract class AbstractParallelNBodySimulationTest extends AbstractNBodySimulationTest {

    /* more than one thread, so that the bodies are split into several blocks */
    private static final int NUM_THREADS = 2;
    private static final double DT = 0.01;
    private static final int N_BODIES = 50;
    private static final int STEPS = 20;
    private static final long SEED = 7;

    /**
     * Builds the simulation under test.
     *
     * @param bodies     the bodies of the simulation
     * @param dt         the virtual time elapsed at each step
     * @param numThreads the maximum number of threads
     * @return the simulation
     */
    protected abstract AbstractNBodySimulation create(List<? extends Body> bodies, double dt,
            int numThreads);

    @Override
    protected final AbstractNBodySimulation create(final List<? extends Body> bodies, final double dt) {
        return create(bodies, dt, NUM_THREADS);
    }

    /**
     * Returns the prefix of the names of the threads of the simulation under test.
     *
     * @return the prefix of the thread names
     */
    protected abstract String threadNamePrefix();

    @Test
    void nonPositiveThreadNumberIsRejected() {
        final List<Body> bodies = TestBodySets.twoBodies();
        assertThrows(IllegalArgumentException.class, () -> create(bodies, DT, 0));
        assertThrows(IllegalArgumentException.class, () -> create(bodies, DT, -1));
    }

    /*
     * Every body runs the same operations, in the same order, whatever the thread
     * that updates it: the result must be identical, not just close.
     */
    @ParameterizedTest
    @ValueSource(ints = { 1, 2, 3, 7, N_BODIES, 2 * N_BODIES })
    void sameResultAsTheSequentialSimulation(final int numThreads) {
        final List<Body> expected = BodySets.random(N_BODIES, SEED);
        final List<Body> actual = BodySets.random(N_BODIES, SEED);
        try (NBodySimulation sequential = new SequentialNBodySimulation(expected, DT);
                NBodySimulation parallel = create(actual, DT, numThreads)) {
            for (int i = 0; i < STEPS; i++) {
                sequential.step();
                parallel.step();
            }
            for (int i = 0; i < N_BODIES; i++) {
                assertEquals(expected.get(i).getPos(), actual.get(i).getPos());
                assertEquals(expected.get(i).getVel(), actual.get(i).getVel());
            }
        }
    }

    @Test
    void failureOnABodyIsReportedWithItsCause() {
        final List<Body> bodies = new ArrayList<>(BodySets.random(N_BODIES, SEED));
        bodies.add(new FailingBody(N_BODIES, new Point2D(5, 5)));
        try (NBodySimulation sim = create(bodies, DT)) {
            final IllegalStateException e = assertThrows(IllegalStateException.class, sim::step);
            assertSame(FailingBody.FAILURE, e.getCause());
            // the state is no longer consistent: the following steps fail as well
            assertSame(FailingBody.FAILURE, assertThrows(IllegalStateException.class, sim::step).getCause());
            assertEquals(0, sim.getIteration());
        }
    }

    @Test
    void stepAfterCloseFails() {
        final NBodySimulation sim = create(TestBodySets.threeBodies(), DT, NUM_THREADS);
        sim.step();
        sim.close();
        assertThrows(IllegalStateException.class, sim::step);
        // closing twice has no effect
        sim.close();
    }

    @Test
    void closeStopsEveryThread() throws InterruptedException {
        try (NBodySimulation sim = create(BodySets.random(N_BODIES, SEED), DT, NUM_THREADS)) {
            sim.step();
        }
        // the threads stop asynchronously: the timeout of the class fails the test
        // if they never do
        while (this.liveThreads() > 0) {
            Thread.sleep(10);
        }
    }

    private long liveThreads() {
        return Thread.getAllStackTraces().keySet().stream()
                .filter(Thread::isAlive)
                .filter(t -> t.getName().startsWith(this.threadNamePrefix()))
                .count();
    }
}
