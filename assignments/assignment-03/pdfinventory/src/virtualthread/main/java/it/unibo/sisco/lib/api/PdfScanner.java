package it.unibo.sisco.lib.api;

import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Builds, asynchronously, the inventory of the PDF files found in a directory
 * tree.
 *
 * @author Alessandro Rebosio
 */
public interface PdfScanner {

    /**
     * Starts building the inventory of all the PDF files found in the given
     * directory and, recursively, in its subdirectories. The method returns at
     * once, without waiting for the inventory to be ready.
     *
     * @param directory the directory to search
     * @return a future completed with the inventory when every PDF file has been
     *         read
     */
    CompletableFuture<List<PdfInfo>> getPdfInventory(Path directory);
}
