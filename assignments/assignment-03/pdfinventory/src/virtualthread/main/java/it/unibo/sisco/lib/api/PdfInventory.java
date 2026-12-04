package it.unibo.sisco.lib.api;

import java.util.List;

/**
 * The inventory of the PDF files found in a directory and in all its
 * subdirectories.
 *
 * @author Alessandro Rebosio
 * @param files the PDF files found, as an unmodifiable list
 */
public record PdfInventory(List<PdfFile> files) {

    /**
     * Creates an inventory holding a copy of the given files, so later changes to
     * the list passed in do not affect it.
     *
     * @param files the PDF files found
     * @throws NullPointerException if {@code files} is {@code null} or contains
     *                              {@code null}
     */
    public PdfInventory {
        files = List.copyOf(files);
    }
}
