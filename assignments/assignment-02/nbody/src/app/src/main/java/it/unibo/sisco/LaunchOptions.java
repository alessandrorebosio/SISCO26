package it.unibo.sisco;

import java.util.Optional;

import com.google.common.base.Preconditions;

import it.unibo.sisco.controller.api.Configuration;
import it.unibo.sisco.model.api.simulation.SimulatorTypes;

/**
 * Options given on the command line when the simulation is launched:
 * {@code --simulator=sequential|thread|executors}, {@code --threads=<n>},
 * {@code --body=<n>}, {@code --step=<n>} and {@code --cli}.
 *
 * @author Alessandro Rebosio
 * @param cli           whether the simulation runs on the console, without the
 *                      GUI
 * @param configuration the configuration to run, or empty if no option was
 *                      given and the user chooses it in the GUI
 */
public record LaunchOptions(boolean cli, Optional<Configuration> configuration) {

    /**
     * Reads the launch options. The missing ones take the values of the default
     * {@link Configuration}; the threads are ignored by the sequential simulator.
     *
     * @param args the command-line arguments
     * @return the launch options
     * @throws IllegalArgumentException if an option is unknown or has an invalid
     *                                  value
     */
    public static LaunchOptions parse(final String... args) {
        if (args.length == 0) {
            return new LaunchOptions(false, Optional.empty());
        }
        final Configuration defaults = new Configuration();
        SimulatorTypes simulator = defaults.simulator();
        Optional<Integer> threads = Optional.empty();
        int bodies = defaults.bodies();
        int steps = defaults.iterations();
        boolean cli = false;
        for (final String arg : args) {
            final String[] option = arg.split("=", 2);
            final String value = option.length == 2 ? option[1] : "";
            switch (option[0]) {
                case "--simulator" -> simulator = parseSimulator(value);
                case "--threads" -> threads = Optional.of(parsePositive(arg, value));
                case "--body" -> bodies = parsePositive(arg, value);
                case "--step" -> steps = parsePositive(arg, value);
                case "--cli" -> cli = true;
                default -> throw new IllegalArgumentException("Unknown option: " + arg);
            }
        }
        final Configuration configuration = threads.isPresent() && simulator.isThreadNumberConfigurable()
                ? new Configuration(simulator, bodies, steps, threads)
                : new Configuration(simulator, bodies, steps);
        return new LaunchOptions(cli, Optional.of(configuration));
    }

    private static SimulatorTypes parseSimulator(final String name) {
        return switch (name) {
            case "sequential" -> SimulatorTypes.SEQUENTIAL;
            case "thread" -> SimulatorTypes.SYSTEM_THREAD;
            case "executors" -> SimulatorTypes.EXECUTORS;
            default -> throw new IllegalArgumentException("Unknown simulator: " + name);
        };
    }

    private static int parsePositive(final String arg, final String value) {
        Preconditions.checkArgument(value.matches("[1-9]\\d{0,8}"), "Not a positive integer: %s", arg);
        return Integer.parseInt(value);
    }
}
