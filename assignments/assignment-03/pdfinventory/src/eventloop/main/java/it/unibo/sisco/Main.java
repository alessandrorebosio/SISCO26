package it.unibo.sisco;

import java.nio.file.Path;
import java.text.Normalizer;
import java.util.List;
import java.util.function.Function;

import io.vertx.core.Vertx;
import it.unibo.sisco.lib.api.PdfFile;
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
     * Starts the application, scanning the given directory for PDF files and
     * printing the inventory.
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
                    final Function<PdfFile, String> name = pdf -> composed(pdf.name());
                    final Function<PdfFile, String> folder = pdf -> composed(String.valueOf(pdf.path().getParent()));
                    final int nameWidth = columnWidth(inventory.files(), name);
                    final int pathWidth = columnWidth(inventory.files(), folder);
                    final String row = "%-" + nameWidth + "s  %-" + pathWidth + "s  %5s pagine%n";
                    inventory.files().forEach(pdf ->
                        System.out.printf(row, name.apply(pdf), folder.apply(pdf), pdf.pages()));
                    vertx.close();
                })
                .onFailure(error -> {
                    System.err.println("Error while scanning directory: " + error.getMessage());
                    vertx.close();
                });
    }

    /**
     * Computes the width of a printed column, that is the length of its longest value.
     *
     * @param files the files listed in the column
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
