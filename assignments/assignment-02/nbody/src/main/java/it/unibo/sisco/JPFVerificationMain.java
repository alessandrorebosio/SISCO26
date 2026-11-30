package it.unibo.sisco;

import java.util.List;

import it.unibo.sisco.model.api.Body;
import it.unibo.sisco.model.api.NBodySimulation;
import it.unibo.sisco.model.impl.body.BodySets;
import it.unibo.sisco.model.impl.simulation.SequentialNBodySimulation;

/**
 * Main class to run the verification with JPF.
 */
public final class JPFVerificationMain {

    private static final int N_STEPS = 3;
    private static final double EPSILON = 1e-9;

    /*jcjj */
    private JPFVerificationMain() {
    }

    /**
     * Main method to run the verification with JPF.
     *
     * @param args unused
     */
    public static void main(final String[] args) {
        final List<Body> seqBodies = BodySets.threeBodies();
        final NBodySimulation sequential = new SequentialNBodySimulation(seqBodies);
        runSteps(sequential, N_STEPS);

        // 2. Verifica NThreadNBodySimulation + MonitorBarrier
        /*final List<Body> nThreadBodies = BodySets.threeBodies();
        final NBodySimulation nThreadSim = new NThreadNBodySimulation(nThreadBodies);
        runSteps(nThreadSim, N_STEPS);
        assertSameState(seqBodies, nThreadBodies);

        // 3. Verifica FixedThreadNBodySimulation + MonitorBarrier
        final List<Body> fixedThreadBodies = BodySets.threeBodies();
        // Nota: usa 2 worker per contenere gli interleaving in JPF
        final NBodySimulation fixedThreadSim = new FixedThreadNBodySimulation(fixedThreadBodies, 2);
        runSteps(fixedThreadSim, N_STEPS);
        assertSameState(seqBodies, fixedThreadBodies);
        */
    }

    private static void runSteps(final NBodySimulation sim, final int steps) {
        for (int i = 0; i < steps; i++) {
            sim.step();
        }
    }

    private static void assertSameState(final List<Body> expected, final List<Body> actual) {
        assert expected.size() == actual.size() : "Body count mismatch";
        for (int i = 0; i < expected.size(); i++) {
            final Body b1 = expected.get(i);
            final Body b2 = actual.get(i);
            assert Math.abs(b1.getPos().x() - b2.getPos().x()) < EPSILON : "X position mismatch on body " + i;
            assert Math.abs(b1.getPos().y() - b2.getPos().y()) < EPSILON : "Y position mismatch on body " + i;
            assert Math.abs(b1.getVel().x() - b2.getVel().x()) < EPSILON : "X velocity mismatch on body " + i;
            assert Math.abs(b1.getVel().y() - b2.getVel().y()) < EPSILON : "Y velocity mismatch on body " + i;
        }
    }
}