package it.unibo.sisco.view.impl;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

import it.unibo.sisco.controller.api.Configuration;
import it.unibo.sisco.controller.api.Controller;
import it.unibo.sisco.controller.api.SimulationEvents;
import it.unibo.sisco.model.api.entity.Body;
import it.unibo.sisco.view.api.SimulationView;

/**
 * Console implementation of {@link SimulationView}: it starts the simulation as
 * soon as it is initialised, since there is no Start button, and prints the
 * selected configuration, progress, lifecycle notifications and elapsed time
 * to standard output.
 *
 * @author Enrico Bartocetti
 */
@SuppressWarnings("PMD.SystemPrintln") // a console view writes on standard output by design
public final class ConsoleReadonlySimulationView implements SimulationView {

    private static final double NANOS_PER_SECOND = 1_000_000_000.0;
    private static final int DISPLAYS_PER_DOT = 10;

    private final Controller controller;
    private int executed;

    /**
     * Creates a console view.
     *
     * @param controller the controller to start when the view is initialised
     */
    public ConsoleReadonlySimulationView(final Controller controller) {
        this.controller = controller;
    }

    /**
     * {@inheritDoc}
     *
     * <p>
     * There is no Start button on the console, so the simulation is started
     * here: it must already have been configured.
     */
    @Override
    public void init() {
        this.controller.handleEvent(SimulationEvents.START, Optional.empty());
    }

    @Override
    public void display(final List<Body> bodies, final long nanos, final double vt, final long iteration) {
        this.executed++;
        this.executed %= DISPLAYS_PER_DOT;
        if (this.executed == 0) {
            System.out.print(".");
        }
    }

    @Override
    public void selectedConfiguration(final Configuration config) {
        System.out.println("Simulator: " + config.simulator()
            + ", bodies: " + config.bodies()
            + ", iterations: " + config.iterations()
            + config.threadsNumber().map(threads -> ", threads: " + threads).orElse(""));
    }

    @Override
    public void simulationStarted() {
        System.out.println("Simulation started");
    }

    @Override
    public void simulationPaused() {
        System.out.println("Simulation paused");
    }

    @Override
    public void simulationSingleStep() {
        System.out.println("Step executed");
    }

    @Override
    public void simulationOver(final long timeElapsedNanos) {
        System.out.println("\nSimulation over");
        System.out.printf(Locale.ROOT, "Time elapsed: %.3f s%n", timeElapsedNanos / NANOS_PER_SECOND);
    }

}
