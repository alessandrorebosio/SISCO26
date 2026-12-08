package it.unibo.sisco;

import java.nio.file.Path;

import io.vertx.core.Vertx;
import it.unibo.sisco.lib.api.PdfScanner;
import it.unibo.sisco.lib.core.VertxPdfScanner;

/**
 * Entry point of the event-loop version of the inventory.
 *
 * @author Matteo Monari
 */
@SuppressWarnings("PMD.SystemPrintln")
public final class Main {

    private Main() {
    }

    /**
     * Starts the application, scanning the given directory for PDF files and printing the inventory.
     *
     * @param args the command-line arguments: optional target directory path
     */
    public static void main(final String[] args) {
        final Path directory = args.length > 0 ? Path.of(args[0]) : Path.of(".");
        final Vertx vertx = Vertx.vertx();
        final PdfScanner scanner = new VertxPdfScanner(vertx);

        scanner.getPdfInventory(directory)
                .onSuccess(inventory -> {
                    System.out.println("Found " + inventory.files().size() + " PDF files:");
                    inventory.files().forEach(pdf ->
                            System.out.println(" - " + pdf.name() + " (" + pdf.pages() + " pages) -> " + pdf.path())
                    );
                    vertx.close();
                })
                .onFailure(error -> {
                    System.err.println("Error while scanning directory: " + error.getMessage());
                    vertx.close();
                });
    }
}