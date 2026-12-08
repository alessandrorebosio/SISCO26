package it.unibo.sisco.lib.core;

import java.io.IOException;
import java.nio.file.Path;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;

/**
 * Utility class to count the pages of a PDF file using Apache PDFBox.
 *
 */
final class PageCounter {

    private PageCounter() { }

    /**
     * Returns the number of pages of the given PDF file.
     *
     * @param file the PDF file to read
     * @return the number of pages of the file
     * @throws IOException if the file cannot be read or is not a valid PDF
     */
    static int count(final Path file) throws IOException {
        try (PDDocument document = Loader.loadPDF(file.toFile())) {
            return document.getNumberOfPages();
        }
    }
}
