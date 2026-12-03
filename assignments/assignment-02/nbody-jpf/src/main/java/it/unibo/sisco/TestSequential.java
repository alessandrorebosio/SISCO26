package it.unibo.sisco;

import java.util.Optional;

import it.unibo.sisco.controller.api.Configuration;
import it.unibo.sisco.controller.api.Controller;
import it.unibo.sisco.controller.api.SimulationEvents;
import it.unibo.sisco.controller.impl.SimulationController;
import it.unibo.sisco.model.api.simulation.SimulatorTypes;

public class TestSequential {

    private static final int N_BODIES = 10;
    private static final int N_ITERATIONS = 5;

    public static void main(String[] args) {
        final Controller sequentialSimulation = new SimulationController();
        sequentialSimulation.handleEvent(
            SimulationEvents.SET_CONFIGURATION,
            Optional.of(new Configuration(
                SimulatorTypes.SEQUENTIAL,
                N_BODIES,
                N_ITERATIONS
            ))
        );
        sequentialSimulation.handleEvent(SimulationEvents.START, Optional.empty());
        sequentialSimulation.run();
    }
}
