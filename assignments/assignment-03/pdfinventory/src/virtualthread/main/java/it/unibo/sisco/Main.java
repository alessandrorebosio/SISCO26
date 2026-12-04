package it.unibo.sisco;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.concurrent.CompletionException;

import it.unibo.sisco.lib.api.PdfInventory;
import it.unibo.sisco.lib.core.VirtualThreadsPdfScanner;

/**
 * Example of use of the virtual-threads version of the inventory.
 *
 * <p>
 * Usage: {@code virtualthread [directory] [maxOpenFiles]}.
 */
@SuppressWarnings("PMD.SystemPrintln") // a command-line example: its output is the inventory
public final class Main {

    private static final String USAGE = "usage: virtualthread [directory] [maxOpenFiles]";
    private static final int DEFAULT_MAX_OPEN_FILES = 64;

    private Main() {
    }

    /**
     * Prints the inventory of a directory, one PDF file per line.
     *
     * @param args the directory to search and the most PDF files open at the same
     *             time, both optional
     */
    public static void main(final String[] args) {
        final Path directory = directory(args)
                .orElseThrow(() -> new IllegalArgumentException("not a directory\n" + USAGE));
        final int maxOpenFiles = maxOpenFiles(args)
                .orElseThrow(() -> new IllegalArgumentException("maxOpenFiles must be a positive number\n" + USAGE));

        try {
            print(new VirtualThreadsPdfScanner(maxOpenFiles).getPdfInventory(directory).join());
        } catch (final CompletionException e) {
            System.err.println("cannot scan: " + e.getCause().getMessage());
        }
    }

    /**
     * Reads the directory to search from the arguments.
     *
     * @param args the command-line arguments
     * @return the first argument, or the current directory; empty if it is not a
     *         directory
     */
    private static Optional<Path> directory(final String[] args) {
        return Optional.of(Path.of(args.length > 0 ? args[0] : "."))
                .filter(Files::isDirectory);
    }

    /**
     * Reads the most PDF files open at the same time from the arguments.
     *
     * @param args the command-line arguments
     * @return the second argument, or the default; empty if it is not a positive
     *         number
     */
    private static OptionalInt maxOpenFiles(final String[] args) {
        if (args.length < 2) {
            return OptionalInt.of(DEFAULT_MAX_OPEN_FILES);
        }
        try {
            final int value = Integer.parseInt(args[1]);
            return value > 0 ? OptionalInt.of(value) : OptionalInt.empty();
        } catch (final NumberFormatException e) {
            return OptionalInt.empty();
        }
    }

    /**
     * Prints one line for every PDF file: pages, name and location.
     *
     * @param inventory the inventory to print
     */
    private static void print(final PdfInventory inventory) {
        inventory.files().forEach(
                file -> System.out.println(file.pages() + "\t" + file.name() + "\t" + file.path().getParent()));
    }
}
