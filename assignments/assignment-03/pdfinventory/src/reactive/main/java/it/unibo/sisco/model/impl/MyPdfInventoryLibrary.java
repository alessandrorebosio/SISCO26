package it.unibo.sisco.model.impl;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;

import io.reactivex.rxjava3.core.BackpressureStrategy;
import io.reactivex.rxjava3.core.Flowable;
import io.reactivex.rxjava3.schedulers.Schedulers;
import it.unibo.sisco.model.api.PdfInfo;
import it.unibo.sisco.model.api.PdfInventoryLibrary;

/**
 * Reactive implementation of the PDF inventory library.
 *
 * @author Enrico Bartocetti
 */
public class MyPdfInventoryLibrary implements PdfInventoryLibrary {

    /**
     * Creates a PDF inventory library.
     */
    public MyPdfInventoryLibrary() {
        // No initialization is required.
    }

    /**
     * Searches a directory tree on an I/O scheduler and emits readable PDF information.
     *
     * @param directory the directory to search
     * @return a buffered flow of discovered PDF information
     */
    @Override
    public Flowable<PdfInfo> getPdfInventory(final File directory) {
        return Flowable.<PdfInfo>create(emitter -> {
            try {
                Files.walkFileTree(directory.toPath(), new PdfVisitor(emitter));
                emitter.onComplete();
            } catch (final IOException e) {
                emitter.tryOnError(e);
            }
        }, BackpressureStrategy.BUFFER).subscribeOn(Schedulers.io());
    }

}
