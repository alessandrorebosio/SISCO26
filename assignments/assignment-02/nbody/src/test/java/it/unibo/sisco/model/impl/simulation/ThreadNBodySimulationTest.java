package it.unibo.sisco.model.impl.simulation;

import it.unibo.sisco.model.api.entity.Body;

import java.util.List;

class ThreadNBodySimulationTest extends AbstractNBodySimulationTest {

    /* more than one thread, so that the bodies are split into several blocks */
    private static final int NUM_THREADS = 2;

    @Override
    protected AbstractNBodySimulation create(final List<? extends Body> bodies, final double dt) {
        return new ThreadNBodySimulation(bodies, dt, NUM_THREADS);
    }

    @Override
    protected AbstractNBodySimulation createWithDefaultTimeStep(final List<? extends Body> bodies) {
        return new ThreadNBodySimulation(bodies, NUM_THREADS);
    }
}
