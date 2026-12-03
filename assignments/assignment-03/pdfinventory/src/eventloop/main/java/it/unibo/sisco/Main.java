package it.unibo.sisco;

import io.vertx.core.Vertx;

/**
 * Entry point of the event-loop version of the inventory.
 *
 * <p>For now it only runs one task on a Vert.x event loop and then closes Vert.x, to show that the subproject builds
 * and runs.
 */
@SuppressWarnings("PMD.SystemPrintln") // placeholder output until the inventory is implemented
public final class Main {

    private Main() {
    }

    /**
     * Starts the program.
     *
     * @param args the command-line arguments, currently unused
     */
    public static void main(final String[] args) {
        final Vertx vertx = Vertx.vertx();
        vertx.runOnContext(ignored -> {
            System.out.println("eventloop: hello from " + Thread.currentThread().getName());
            vertx.close();
        });
    }
}
