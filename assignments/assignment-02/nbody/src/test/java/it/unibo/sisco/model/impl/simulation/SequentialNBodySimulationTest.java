package it.unibo.sisco.model.impl.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import it.unibo.sisco.model.api.entity.Body;
import it.unibo.sisco.model.api.geometry.Point2D;
import it.unibo.sisco.model.api.simulation.NBodySimulation;
import it.unibo.sisco.model.impl.entity.TestBodySets;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

class SequentialNBodySimulationTest extends AbstractNBodySimulationTest {

    @Override
    protected AbstractNBodySimulation create(final List<? extends Body> bodies, final double dt) {
        return new SequentialNBodySimulation(bodies, dt);
    }

    @Override
    protected AbstractNBodySimulation createWithDefaultTimeStep(final List<? extends Body> bodies) {
        return new SequentialNBodySimulation(bodies);
    }

    @Test
    void failureOnABodyReachesTheCaller() {
        final List<Body> bodies = new ArrayList<>(TestBodySets.threeBodies());
        bodies.add(new FailingBody(3, new Point2D(5, 5)));
        try (NBodySimulation sim = create(bodies, 0.01)) {
            assertSame(FailingBody.FAILURE, assertThrows(UnsupportedOperationException.class, sim::step));
            assertEquals(0, sim.getIteration());
        }
    }
}
