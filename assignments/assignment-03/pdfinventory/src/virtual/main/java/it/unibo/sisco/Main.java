package it.unibo.sisco;

/**
 * Entry point of the virtual-threads version of the inventory.
 *
 * <p>For now it only starts a virtual thread and waits for it, to show that the subproject builds and runs.
 */
@SuppressWarnings("PMD.SystemPrintln") // placeholder output until the inventory is implemented
public final class Main {

    private Main() {
    }

    /**
     * Starts the program.
     *
     * @param args the command-line arguments, currently unused
     * @throws InterruptedException if the main thread is interrupted while waiting for the virtual thread
     */
    public static void main(final String[] args) throws InterruptedException {
        final Thread worker = Thread.ofVirtual()
            .name("inventory")
            .start(() -> System.out.println("virtual: hello from " + Thread.currentThread()));
        worker.join();
    }
}
