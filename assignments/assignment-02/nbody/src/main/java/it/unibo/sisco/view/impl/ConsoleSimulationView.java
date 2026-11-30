package it.unibo.sisco.view.impl;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Scanner;

import it.unibo.sisco.controller.api.Configuration;
import it.unibo.sisco.controller.api.Controller;
import it.unibo.sisco.controller.api.SimulationEvents;
import it.unibo.sisco.model.api.entity.Body;
import it.unibo.sisco.model.api.simulation.SimulatorTypes;
import it.unibo.sisco.view.api.SimulationView;

/**
 * Console implementation of {@link SimulationView}: it asks on standard input
 * which simulator to use, starts the simulation with the configured thread count
 * when supported, and prints the configuration and elapsed time on standard output.
 */
@SuppressWarnings("PMD.SystemPrintln") // a console view writes on standard output by design
public final class ConsoleSimulationView implements SimulationView {

    private static final double NANOS_PER_SECOND = 1_000_000_000.0;

    private final Controller controller;
    private final int nBodies;
    private final int iterations;
    private final int threadsNumber;

    /**
     * Creates a console view connected to the given controller.
     *
     * @param controller the controller used to select the simulator
     * @param nBodies the number of bodies in the simulation
     * @param iterations the number of simulation iterations
     * @param threadNumber the thread count used when the selected simulator supports configuration
     */
    public ConsoleSimulationView(final Controller controller, final int nBodies, final int iterations, final int threadNumber) {
        this.controller = controller;
        this.nBodies = nBodies;
        this.iterations = iterations;
        this.threadsNumber = threadNumber;
    }

    @Override
    public void init() {
        final SimulatorTypes[] simulators = SimulatorTypes.values();
        System.out.println("SELECT THE SIMULATOR TO USE:");
        for (int i = 0; i < simulators.length; i++) {
            System.out.println((i + 1) + ") " + simulators[i]);
        }
        final SimulatorTypes sim;
        try (Scanner sc = new Scanner(System.in, StandardCharsets.UTF_8)) {
            sim = simulators[readChoice(sc, simulators.length) - 1];
        }
        final Optional<Integer> tNum;
        if (sim.isThreadNumberConfigurable()) {
            tNum = Optional.of(this.threadsNumber);
        } else {
            tNum = Optional.empty();
        }
        this.controller.handleEvent(
            SimulationEvents.SET_CONFIGURATION,
            Optional.of(new Configuration(sim, this.nBodies, this.iterations, tNum))
        );
        this.controller.handleEvent(SimulationEvents.START, Optional.empty());
    }

    /*
     * Reads lines until one holds a number between 1 and max.
     */
    private static int readChoice(final Scanner sc, final int max) {
        while (true) {
            System.out.print("> ");
            try {
                final int choice = Integer.parseInt(sc.nextLine().trim());
                if (choice >= 1 && choice <= max) {
                    return choice;
                }
            } catch (final NumberFormatException e) {
                System.out.println("Not a number: try again.");
            }
        }
    }

    @Override
    public void display(final List<Body> bodies, final long nanos, final double vt, final long iteration) {
        // Show nothing
    }

    @Override
    public void selectedConfiguration(final Configuration config) {
        System.out.println("SELECTED SIMULATOR: " + config.simulator());
        System.out.println("BODIES: " + config.bodies());
        System.out.println("ITERATIONS: " + config.iterations());
    }

    @Override
    public void simulationOver(final long timeElapsedNanos) {
        System.out.println("Simulation over");
        System.out.printf(Locale.ROOT, "Time elapsed: %.3f s%n", timeElapsedNanos / NANOS_PER_SECOND);
    }
}
