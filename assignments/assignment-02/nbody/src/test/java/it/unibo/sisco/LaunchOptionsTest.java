package it.unibo.sisco;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;

import org.junit.jupiter.api.Test;

import it.unibo.sisco.controller.api.Configuration;
import it.unibo.sisco.model.api.simulation.SimulatorTypes;

class LaunchOptionsTest {

    private static final int BODIES = 500;
    private static final int STEPS = 20;
    private static final int THREADS = 8;

    private static Configuration configurationOf(final String... args) {
        return LaunchOptions.parse(args).configuration().orElseThrow();
    }

    private static void assertRejected(final String... args) {
        assertThrows(IllegalArgumentException.class, () -> LaunchOptions.parse(args));
    }

    @Test
    void noArgumentsLeaveTheChoiceToTheGui() {
        final LaunchOptions options = LaunchOptions.parse();
        assertFalse(options.cli());
        assertTrue(options.configuration().isEmpty());
    }

    @Test
    void missingOptionsTakeTheirDefault() {
        final LaunchOptions options = LaunchOptions.parse("--body=" + BODIES);
        assertFalse(options.cli());
        assertEquals(
            new Configuration(SimulatorTypes.SEQUENTIAL, BODIES, new Configuration().iterations()),
            options.configuration().orElseThrow()
        );
        assertEquals(new Configuration(SimulatorTypes.SYSTEM_THREAD), configurationOf("--simulator=thread"));
    }

    @Test
    void everyOptionIsRead() {
        final LaunchOptions options = LaunchOptions.parse(
            "--simulator=executors", "--threads=" + THREADS, "--body=" + BODIES, "--step=" + STEPS, "--cli"
        );
        assertTrue(options.cli());
        assertEquals(
            new Configuration(SimulatorTypes.EXECUTORS, BODIES, STEPS, Optional.of(THREADS)),
            options.configuration().orElseThrow()
        );
        assertEquals(SimulatorTypes.SYSTEM_THREAD, configurationOf("--simulator=thread").simulator());
    }

    @Test
    void theSequentialSimulatorIgnoresTheThreads() {
        assertEquals(Optional.empty(), configurationOf("--threads=" + THREADS).threadsNumber());
    }

    @Test
    void invalidOptionsAreRejected() {
        assertRejected("--simulator=quantum");
        assertRejected("--simulator");
        assertRejected("--body=abc");
        assertRejected("--body=0");
        assertRejected("--step=-5");
        assertRejected("--threads=1.5");
        assertRejected("--bodies=10");
        assertRejected("8");
    }
}
