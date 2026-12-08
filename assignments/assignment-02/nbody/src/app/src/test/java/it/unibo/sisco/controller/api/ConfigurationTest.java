package it.unibo.sisco.controller.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;

import org.junit.jupiter.api.Test;

import it.unibo.sisco.model.api.simulation.SimulatorTypes;

class ConfigurationTest {

    private static final int DEFAULT_BODIES = 5000;
    private static final int DEFAULT_ITERATIONS = 100;
    private static final int BODIES = 10;
    private static final int ITERATIONS = 20;

    @Test
    void defaultConfigurationIsSequential() {
        assertEquals(
            new Configuration(SimulatorTypes.SEQUENTIAL, DEFAULT_BODIES, DEFAULT_ITERATIONS, Optional.empty()),
            new Configuration()
        );
    }

    @Test
    void parallelSimulatorsGetTheDefaultThreads() {
        final Optional<Integer> threads = Optional.of(Runtime.getRuntime().availableProcessors() + 1);
        assertEquals(threads, new Configuration(SimulatorTypes.SYSTEM_THREAD).threadsNumber());
        assertEquals(threads, new Configuration(SimulatorTypes.EXECUTORS, BODIES, ITERATIONS).threadsNumber());
        assertTrue(new Configuration(SimulatorTypes.SEQUENTIAL, BODIES, ITERATIONS).threadsNumber().isEmpty());
    }

    @Test
    void invalidValuesAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new Configuration(SimulatorTypes.SEQUENTIAL, 0, ITERATIONS));
        assertThrows(IllegalArgumentException.class, () -> new Configuration(SimulatorTypes.SEQUENTIAL, BODIES, -1));
        assertThrows(
            IllegalArgumentException.class,
            () -> new Configuration(SimulatorTypes.SEQUENTIAL, BODIES, ITERATIONS, Optional.of(2))
        );
        assertThrows(
            IllegalArgumentException.class,
            () -> new Configuration(SimulatorTypes.EXECUTORS, BODIES, ITERATIONS, Optional.of(0))
        );
    }
}
