package it.unibo.sisco;

import java.util.Optional;

import it.unibo.sisco.controller.api.Controller;
import it.unibo.sisco.controller.api.SimulationEvents;
import it.unibo.sisco.controller.impl.SimulationController;
import it.unibo.sisco.view.impl.ConsoleReadonlySimulationView;
import it.unibo.sisco.view.impl.SwingSimulationView;

/**
 * Entry point of the N-body simulation: it opens the Swing GUI, or runs on the
 * console with {@code --cli}. See {@link LaunchOptions} for the options.
 *
 * @author Enrico Bartocetti
 */
public final class Main {

    private static final int WINDOW_HEIGHT = 600;
    private static final int WINDOW_WIDTH = WINDOW_HEIGHT + 220;

    private Main() {
    }

    /**
     * Runs the simulation.
     *
     * @param args command-line arguments, see {@link LaunchOptions}
     * @throws IllegalArgumentException if the options are not valid
     */
    public static void main(final String[] args) {
        final LaunchOptions options = LaunchOptions.parse(args);
        final Controller simulation = new SimulationController();
        simulation.attachView(options.cli()
                ? new ConsoleReadonlySimulationView(simulation)
                : new SwingSimulationView(simulation, WINDOW_WIDTH, WINDOW_HEIGHT));
        options.configuration()
                .ifPresent(c -> simulation.handleEvent(SimulationEvents.SET_CONFIGURATION, Optional.of(c)));
        simulation.run();
    }
}
