package it.unibo.sisco.model.api;

import java.io.File;

import io.reactivex.rxjava3.core.Flowable;

/**
 * Provides reactive access to PDF inventory operations.
 *
 * @author Enrico Bartocetti
 */
public interface PdfInventoryLibrary {

    /**
     * Searches a directory tree and emits information for each readable PDF file.
     * The order of the results is not specified.
     *
     * @param directory the directory to search
     * @return a flow that emits one {@link PdfInfo} for each discovered PDF
     */
    Flowable<PdfInfo> getPdfInventory(File directory);

}
