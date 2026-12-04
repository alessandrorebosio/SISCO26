package it.unibo.sisco.lib.core;

import java.io.IOException;
import java.nio.file.Path;

/**
 * Counts the pages of a PDF file.
 *
 * @author Alessandro Rebosio
 */
@FunctionalInterface
interface PageCounter {

    /**
     * Returns the number of pages of the given PDF file.
     *
     * @param file the PDF file to read
     * @return the number of pages of the file
     * @throws IOException if the file cannot be read or is not a valid PDF
     */
    int count(Path file) throws IOException;
}
