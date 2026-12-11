package it.unibo.sisco.model.api;

import java.io.File;

/**
 * Describes a PDF file found during an inventory search.
 *
 * @param fileName the name of the PDF file
 * @param filePath the absolute path of the PDF file
 * @param pageCount the number of pages in the PDF file
 */
public record PdfInfo(String fileName, String filePath, int pageCount) {

    /**
     * Creates PDF information from a file and its page count.
     *
     * @param file the PDF file
     * @param pageCount the number of pages in the PDF file
     */
    public PdfInfo(final File file, final int pageCount) {
        this(file.getName(), file.getAbsolutePath(), pageCount);
    }

}
