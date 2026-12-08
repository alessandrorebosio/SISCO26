package it.unibo.sisco.model.impl.concurrency;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Queue;
import java.util.concurrent.BrokenBarrierException;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import it.unibo.sisco.model.api.concurrency.Barrier;

/**
 * A test that does not end within the timeout is likely stuck on the barrier.
 */
@Timeout(value = 10, unit = TimeUnit.SECONDS)
class MonitorBarrierTest {

    private static final int PARTIES = 4;
    private static final int ROUNDS = 200;

    @Test
    void lessThanOnePartyIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new MonitorBarrier(0));
        assertThrows(IllegalArgumentException.class, () -> new MonitorBarrier(-1));
    }

    @Test
    void singlePartyNeverWaits() throws InterruptedException, BrokenBarrierException {
        final Barrier barrier = new MonitorBarrier(1);
        barrier.await();
        barrier.await();
    }

    /*
     * Every thread counts its arrival before each round: when it is released, all
     * the parties must have arrived, in that round and in no later one.
     */
    @Test
    void releasesEveryRoundOnlyWhenAllThePartiesArrive() throws InterruptedException {
        final Barrier barrier = new MonitorBarrier(PARTIES);
        final AtomicInteger[] arrived = IntStream.range(0, ROUNDS)
                .mapToObj(i -> new AtomicInteger())
                .toArray(AtomicInteger[]::new);
        final Queue<String> errors = new ConcurrentLinkedQueue<>();
        final Thread[] threads = new Thread[PARTIES];
        for (int t = 0; t < PARTIES; t++) {
            threads[t] = Thread.ofPlatform().start(() -> {
                try {
                    for (int round = 0; round < ROUNDS; round++) {
                        arrived[round].incrementAndGet();
                        barrier.await();
                        if (arrived[round].get() != PARTIES) {
                            errors.add("Released too early in round " + round);
                        }
                    }
                } catch (final InterruptedException | BrokenBarrierException e) {
                    errors.add(e.toString());
                }
            });
        }
        for (final Thread t : threads) {
            t.join();
        }
        assertTrue(errors.isEmpty(), errors::toString);
    }

    @Test
    void breakingReleasesTheWaitingThreads() throws InterruptedException {
        final Barrier barrier = new MonitorBarrier(2);
        final AtomicReference<Throwable> outcome = new AtomicReference<>();
        final Thread waiting = awaitInNewThread(barrier, outcome);
        waitUntilBlocked(waiting);
        barrier.breakBarrier();
        waiting.join();
        assertInstanceOf(BrokenBarrierException.class, outcome.get());
    }

    @Test
    void awaitOnABrokenBarrierFails() {
        final Barrier barrier = new MonitorBarrier(2);
        barrier.breakBarrier();
        assertThrows(BrokenBarrierException.class, barrier::await);
        // breaking a broken barrier has no effect
        barrier.breakBarrier();
        assertThrows(BrokenBarrierException.class, barrier::await);
    }

    @Test
    void interruptingAWaitingThreadBreaksTheBarrier() throws InterruptedException {
        final Barrier barrier = new MonitorBarrier(3);
        final AtomicReference<Throwable> interruptedOutcome = new AtomicReference<>();
        final AtomicReference<Throwable> otherOutcome = new AtomicReference<>();
        final Thread interrupted = awaitInNewThread(barrier, interruptedOutcome);
        final Thread other = awaitInNewThread(barrier, otherOutcome);
        waitUntilBlocked(interrupted);
        waitUntilBlocked(other);
        interrupted.interrupt();
        interrupted.join();
        other.join();
        assertInstanceOf(InterruptedException.class, interruptedOutcome.get());
        assertInstanceOf(BrokenBarrierException.class, otherOutcome.get());
        assertThrows(BrokenBarrierException.class, barrier::await);
    }

    @Test
    void lastPartyReleasesTheOthersAndIsNotBlocked() throws InterruptedException, BrokenBarrierException {
        final Barrier barrier = new MonitorBarrier(2);
        final AtomicReference<Throwable> outcome = new AtomicReference<>();
        final Thread waiting = awaitInNewThread(barrier, outcome);
        waitUntilBlocked(waiting);
        barrier.await();
        waiting.join();
        assertNull(outcome.get());
    }

    /**
     * Starts a thread that waits on the barrier once.
     *
     * @param barrier the barrier
     * @param outcome where the exception thrown by {@code await} is stored, if any
     * @return the started thread
     */
    private static Thread awaitInNewThread(final Barrier barrier, final AtomicReference<Throwable> outcome) {
        return Thread.ofPlatform().start(() -> {
            try {
                barrier.await();
            } catch (final InterruptedException | BrokenBarrierException e) {
                outcome.set(e);
            }
        });
    }

    private static void waitUntilBlocked(final Thread t) {
        while (t.getState() != Thread.State.WAITING) {
            Thread.onSpinWait();
        }
        assertEquals(Thread.State.WAITING, t.getState());
    }
}
