package it.unibo.sisco;

import java.nio.file.Path;

import io.vertx.core.Vertx;
import it.unibo.sisco.lib.core.VertxPdfScanner;

/**
 * Entry point of the event-loop version of the inventory.
 *
 * <p>
 * Usage: {@code eventloop [directory]}.
 *
 * @author Matteo Monari
 */
@SuppressWarnings("PMD.SystemPrintln")
public final class Main {

    private Main() {
    }

    /**
     * Prints the PDF files found in a directory tree.
     *
     * @param args the directory to scan, the current one if missing
     */
    public static void main(final String[] args) {
        final Vertx vertx = Vertx.vertx();
        new VertxPdfScanner(vertx)
                .getPdfInventory(Path.of(args.length > 0 ? args[0] : "."))
                .onSuccess(files -> {
                    System.out.println("Found " + files.size() + " PDF files:");
                    files.forEach(pdf -> System.out.printf("%-200s %3d pages%n", pdf.path(), pdf.pages()));
                })
                .onFailure(error -> System.err.println("Error while scanning directory: " + error.getMessage()))
                .onComplete(result -> vertx.close());
    }
}
