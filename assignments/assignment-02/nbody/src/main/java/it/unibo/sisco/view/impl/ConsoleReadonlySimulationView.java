package it.unibo.sisco.view.impl;

import java.util.List;
import java.util.Locale;

import it.unibo.sisco.controller.api.Configuration;
import it.unibo.sisco.model.api.entity.Body;
import it.unibo.sisco.view.api.SimulationView;

/**
 * Read-only console implementation of {@link SimulationView}: it prints the
 * selected configuration, progress, lifecycle notifications and elapsed time
 * to standard output.
 */
@SuppressWarnings("PMD.SystemPrintln") // a console view writes on standard output by design
public final class ConsoleReadonlySimulationView implements SimulationView {

    private static final double NANOS_PER_SECOND = 1_000_000_000.0;
    private static final int DISPLAYS_PER_DOT = 10;
    private int executed;

    @Override
    public void init() {
        // Do nothing
    }

    @Override
    public void display(final List<Body> bodies, final long nanos, final double vt, final long iteration) {
        this.executed++;
        this.executed %= DISPLAYS_PER_DOT;
        if (this.executed == 0)
            System.out.print(".");
    }

    @Override
    public void selectedConfiguration(final Configuration config) {
        System.out.println("SELECTED SIMULATOR: " + config.simulator());
        System.out.println("BODIES: " + config.bodies());
        System.out.println("ITERATIONS: " + config.iterations());
        if (config.threadsNumber().isPresent()) {
            System.out.println("THREADS NUMBER: " + config.threadsNumber().get());
        }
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
