package it.unibo.sisco.model.impl.simulation;

import it.unibo.sisco.model.api.entity.Body;

import java.util.List;

class ThreadNBodySimulationTest extends AbstractParallelNBodySimulationTest {

    private static final int NUM_THREADS = 2;

    @Override
    protected AbstractNBodySimulation create(final List<? extends Body> bodies, final double dt,
            final int numThreads) {
        return new ThreadNBodySimulation(bodies, dt, numThreads);
    }

    @Override
    protected AbstractNBodySimulation createWithDefaultTimeStep(final List<? extends Body> bodies) {
        return new ThreadNBodySimulation(bodies, NUM_THREADS);
    }

    @Override
    protected String threadNamePrefix() {
        return "BodyWorker-";
    }
}
