package it.unibo.sisco;

import it.unibo.sisco.controller.api.Controller;
import it.unibo.sisco.controller.impl.SimulationController;
import it.unibo.sisco.view.impl.SwingSimulationView;

/**
 * Entry point of the N-body simulation: it opens the Swing GUI, where the
 * simulator, the number of bodies and the number of steps are chosen. Start it
 * with {@code ./gradlew run}.
 */
public final class Main {

    private static final int WINDOW_HEIGHT = 600;
    private static final int WINDOW_WIDTH = WINDOW_HEIGHT + 200;

    private Main() { }

    /**
     * Runs the simulation with the GUI.
     *
     * @param args command-line arguments, ignored
     */
    public static void main(final String[] args) {
        final Controller simulation = new SimulationController();
        simulation.attachView(new SwingSimulationView(simulation, WINDOW_WIDTH, WINDOW_HEIGHT));
        simulation.run();
    }
}
