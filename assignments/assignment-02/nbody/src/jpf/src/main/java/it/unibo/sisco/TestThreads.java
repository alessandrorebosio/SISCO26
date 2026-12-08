package it.unibo.sisco;

import java.util.Optional;

import it.unibo.sisco.controller.api.Configuration;
import it.unibo.sisco.controller.api.Controller;
import it.unibo.sisco.controller.api.SimulationEvents;
import it.unibo.sisco.controller.impl.SimulationController;
import it.unibo.sisco.model.api.simulation.SimulatorTypes;

public final class TestThreads {

    private static final int N_BODIES = 4;
    private static final int N_ITERATIONS = 2;
    private static final int N_THREADS = 2;

    public static void main(final String[] args) {
        final Controller threadSimulation = new SimulationController();
        threadSimulation.handleEvent(
            SimulationEvents.SET_CONFIGURATION,
            Optional.of(new Configuration(
                SimulatorTypes.SYSTEM_THREAD,
                N_BODIES,
                N_ITERATIONS,
                Optional.of(N_THREADS)
            ))
        );
        threadSimulation.handleEvent(SimulationEvents.START, Optional.empty());
        threadSimulation.run();
    }
}
