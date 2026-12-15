package it.unibo.sisco;

import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CompletionException;

import it.unibo.sisco.lib.api.PdfInfo;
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
     * Prints the PDF files found in a directory tree.
     *
     * @param args the directory to scan, the current one if missing, and the most
     *             files open at once
     */
    public static void main(final String[] args) {
        final Path directory = Path.of(args.length > 0 ? args[0] : ".");
        final int maxOpenFiles = args.length > 1 ? Integer.parseInt(args[1]) : DEFAULT_MAX_OPEN_FILES;

        try {
            final List<PdfInfo> files = new VirtualThreadsPdfScanner(maxOpenFiles)
                    .getPdfInventory(directory)
                    .join();
            System.out.println("Found " + files.size() + " PDF files:");
            files.forEach(pdf -> System.out.printf("%-200s %3d pages%n", pdf.path(), pdf.pages()));
        } catch (final CompletionException e) {
            System.err.println("Error while scanning directory: " + e.getCause());
        }
    }
}
