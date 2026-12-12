package it.unibo.sisco.model.api;

import java.nio.file.Path;

import com.google.common.base.Preconditions;

/**
 * Describes a PDF file found during an inventory search.
 *
 * @author Enrico Bartocetti
 * @param filePath the absolute path of the PDF file
 * @param pageCount the number of pages in the PDF file
 */
public record PdfInfo(Path filePath, int pageCount) {

    /**
     * Creates PDF information after validating its components.
     *
     * @param filePath the absolute path of the PDF file
     * @param pageCount the number of pages in the PDF file
     * @throws NullPointerException if {@code filePath} is {@code null}
     * @throws IllegalArgumentException if {@code pageCount} is negative
     */
    public PdfInfo {
        Preconditions.checkNotNull(filePath, "Path must not be null");
        Preconditions.checkArgument(pageCount >= 0, "PageCount must not be negative");
    }

    /**
     * Returns the name of the PDF file without its containing directories.
     *
     * @return the file name, for example {@code report.pdf}
     */
    public String fileName() {
        return String.valueOf(this.filePath.getFileName());
    }
}
