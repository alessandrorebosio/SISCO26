package it.unibo.sisco;

import java.nio.file.Path;

import it.unibo.sisco.lib.api.PdfScanner;
import it.unibo.sisco.lib.core.VirtualThreadsPdfScanner;

/**
 * Entry point of the virtual-threads version of the inventory.
 *
 * <p>
 * Usage: {@code virtualthread [directory] [maxOpenFiles]}.
 *
 * @author Alessandro Rebosio
 */
@SuppressWarnings("PMD.SystemPrintln")
public final class Main {

    private static final int DEFAULT_MAX_OPEN_FILES = 64;

    private Main() {
    }

    /**
     * Starts the application, scanning the given directory for PDF files and
     * printing the inventory.
     *
     * @param args the command-line arguments: optional target directory and most
     *             files open at once
     */
    public static void main(final String[] args) {
        final Path directory = args.length > 0 ? Path.of(args[0]) : Path.of(".");
        final int maxOpenFiles = args.length > 1 ? Integer.parseInt(args[1]) : DEFAULT_MAX_OPEN_FILES;
        final PdfScanner scanner = new VirtualThreadsPdfScanner(maxOpenFiles);

        scanner.getPdfInventory(directory)
                .thenAccept(inventory -> {
                    System.out.println("Found " + inventory.files().size() + " PDF files:");
                    inventory.files().forEach(pdf ->
                        System.out.printf("%5s  %-100s  %s%n", pdf.pages(), pdf.name(), pdf.path().getParent()));
                })
                .exceptionally(error -> {
                    final Throwable cause = error.getCause() != null ? error.getCause() : error;
                    System.err.println("Error while scanning directory: " + cause.getMessage());
                    return null;
                })
                .join();
    }
}
