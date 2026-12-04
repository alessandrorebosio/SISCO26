package it.unibo.sisco.lib.api;

import java.nio.file.Path;

import com.google.common.base.Preconditions;

/**
 * A PDF file found while building an inventory.
 *
 * @author Alessandro Rebosio
 * @param path  the location of the file in the file system
 * @param pages the number of pages of the file
 */
public record PdfFile(Path path, int pages) {

    /**
     * Creates a PDF file entry, checking its components.
     *
     * @param path  the location of the file in the file system
     * @param pages the number of pages of the file
     * @throws NullPointerException     if {@code path} is {@code null}
     * @throws IllegalArgumentException if {@code pages} is negative
     */
    public PdfFile {
        Preconditions.checkNotNull(path, "path must not be null");
        Preconditions.checkArgument(pages >= 0, "pages must not be negative");
    }

    /**
     * Returns the name of the file, without the directories that contain it.
     *
     * @return the file name, for example {@code report.pdf}
     */
    public String name() {
        return String.valueOf(this.path.getFileName());
    }
}
