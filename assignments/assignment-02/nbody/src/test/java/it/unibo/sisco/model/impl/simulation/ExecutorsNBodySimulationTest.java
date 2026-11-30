package it.unibo.sisco.model.impl.simulation;

import static org.junit.jupiter.api.Assertions.assertThrows;

import it.unibo.sisco.model.api.entity.Body;
import it.unibo.sisco.model.impl.entity.TestBodySets;

import java.util.List;

import org.junit.jupiter.api.Test;

class ExecutorsNBodySimulationTest extends AbstractNBodySimulationTest {

    /* more than one thread, so that the bodies are updated by several tasks */
    private static final int NUM_THREADS = 2;

    @Override
    protected AbstractNBodySimulation create(final List<? extends Body> bodies, final double dt) {
        return new ExecutorsNBodySimulation(bodies, dt, NUM_THREADS);
    }

    @Override
    protected AbstractNBodySimulation createWithDefaultTimeStep(final List<? extends Body> bodies) {
        return new ExecutorsNBodySimulation(bodies, NUM_THREADS);
    }

    @Test
    void nonPositiveThreadNumberIsRejected() {
        final List<Body> bodies = TestBodySets.twoBodies();
        assertThrows(IllegalArgumentException.class, () -> new ExecutorsNBodySimulation(bodies, 0));
        assertThrows(IllegalArgumentException.class, () -> new ExecutorsNBodySimulation(bodies, -1));
    }
}
