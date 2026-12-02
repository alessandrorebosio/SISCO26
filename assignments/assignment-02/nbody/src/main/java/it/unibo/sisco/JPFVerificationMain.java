package it.unibo.sisco;

import java.util.List;

import it.unibo.sisco.model.api.entity.Body;
import it.unibo.sisco.model.api.simulation.NBodySimulation;
import it.unibo.sisco.model.impl.entity.BodySets;
import it.unibo.sisco.model.impl.simulation.SequentialNBodySimulation;

/**
 * Main class to run the verification with JPF.
 */
public final class JPFVerificationMain {

    private static final int N_STEPS = 3;
    private static final int N_BODIES = 3;
    private static final long SEED = 42L;

    private JPFVerificationMain() {
    }

    /**
     * Main method to run the verification with JPF.
     *
     * @param args unused
     */
    public static void main(final String[] args) {
        final List<Body> seqBodies = BodySets.random(N_BODIES, SEED);
        final NBodySimulation sequential = new SequentialNBodySimulation(seqBodies);
        runSteps(sequential, N_STEPS);

        // 2. Verifica NThreadNBodySimulation + MonitorBarrier
        /*final List<Body> nThreadBodies = BodySets.random(N_BODIES, SEED);
        final NBodySimulation nThreadSim = new NThreadNBodySimulation(nThreadBodies);
        runSteps(nThreadSim, N_STEPS);
        assertSameState(seqBodies, nThreadBodies);

        // 3. Verifica FixedThreadNBodySimulation + MonitorBarrier
        final List<Body> fixedThreadBodies = BodySets.random(N_BODIES, SEED);
        final NBodySimulation fixedThreadSim = new FixedThreadNBodySimulation(fixedThreadBodies);
        runSteps(fixedThreadSim, N_STEPS);
        assertSameState(seqBodies, fixedThreadBodies);
        */
    }

    private static void runSteps(final NBodySimulation sim, final int steps) {
        for (int i = 0; i < steps; i++) {
            sim.step();
        }
    }
}