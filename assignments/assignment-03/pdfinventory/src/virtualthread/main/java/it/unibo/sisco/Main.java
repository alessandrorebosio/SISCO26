package it.unibo.sisco;

import java.nio.file.Path;
import java.text.Normalizer;
import java.util.List;
import java.util.concurrent.CompletionException;
import java.util.function.Function;

import it.unibo.sisco.lib.api.PdfFile;
import it.unibo.sisco.lib.api.PdfInventory;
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
     * printing the inventory. Exits with status 1 if the second argument is not a
     * positive number or the directory cannot be scanned.
     *
     * @param args the command-line arguments: optional target directory and most
     *             files open at once
     */
    public static void main(final String[] args) {
        final Path directory = args.length > 0 ? Path.of(args[0]) : Path.of(".");
        try {
            final int maxOpenFiles = args.length > 1 ? Integer.parseInt(args[1]) : DEFAULT_MAX_OPEN_FILES;
            printInventory(new VirtualThreadsPdfScanner(maxOpenFiles).getPdfInventory(directory).join());
        } catch (final IllegalArgumentException e) {
            System.err.println("maxOpenFiles must be a positive number: " + args[1]);
            System.exit(1);
        } catch (final CompletionException e) {
            System.err.println("Error while scanning directory: " + e.getCause().getMessage());
            System.exit(1);
        }
    }

    /**
     * Prints the number of files found and one aligned row for each of them.
     *
     * @param inventory the inventory to print
     */
    private static void printInventory(final PdfInventory inventory) {
        System.out.println("Found " + inventory.files().size() + " PDF files:");
        final Function<PdfFile, String> name = pdf -> composed(pdf.name());
        final Function<PdfFile, String> folder = pdf -> composed(String.valueOf(pdf.path().getParent()));
        final int nameWidth = columnWidth(inventory.files(), name);
        final int pathWidth = columnWidth(inventory.files(), folder);
        final String row = "%-" + nameWidth + "s  %-" + pathWidth + "s  %5s pagine%n";
        inventory.files().forEach(pdf ->
            System.out.printf(row, name.apply(pdf), folder.apply(pdf), pdf.pages()));
    }

    /**
     * Computes the width of a printed column, that is the length of its longest
     * value.
     *
     * @param files  the files listed in the column
     * @param column extracts from a file the text shown in the column
     * @return the length of the longest text, or 1 if there are no files
     */
    private static int columnWidth(final List<PdfFile> files, final Function<PdfFile, String> column) {
        return files.stream()
                .mapToInt(pdf -> column.apply(pdf).length())
                .max()
                .orElse(1);
    }

    /**
     * Joins letters and accents into single characters. macOS can return them apart,
     * which would count more characters than are shown and break the columns.
     *
     * @param text the text to print
     * @return the text in Unicode composed form (NFC)
     */
    private static String composed(final String text) {
        return Normalizer.normalize(text, Normalizer.Form.NFC);
    }
}
