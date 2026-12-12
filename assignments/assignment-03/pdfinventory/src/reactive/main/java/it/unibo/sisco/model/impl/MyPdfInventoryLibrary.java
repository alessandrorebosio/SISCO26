package it.unibo.sisco.model.impl;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;

import io.reactivex.rxjava3.core.BackpressureStrategy;
import io.reactivex.rxjava3.core.Flowable;
import io.reactivex.rxjava3.core.Maybe;
import io.reactivex.rxjava3.schedulers.Schedulers;
import it.unibo.sisco.model.api.PdfInfo;
import it.unibo.sisco.model.api.PdfInventoryLibrary;

/**
 * Reactive implementation of the PDF inventory library.
 *
 * @author Enrico Bartocetti
 */
public class MyPdfInventoryLibrary implements PdfInventoryLibrary {

    private static final String PDF_EXTENSION = ".pdf";
    private static final int MAX_OPEN_FILES = 64;

    /**
     * Creates a reactive PDF inventory library.
     */
    public MyPdfInventoryLibrary() {
        // No state is required for this implementation.
    }

    /**
     * Searches a directory tree and emits readable PDF information. The tree is
     * walked on an I/O scheduler and the files are read in parallel, so the order
     * of the results is not fixed.
     *
     * @param directory the directory to search
     * @return a flow of discovered PDF information
     */
    @Override
    public Flowable<PdfInfo> getPdfInventory(final File directory) {
        return findFiles(directory.toPath())
                .filter(path -> path.toString().toLowerCase(Locale.ROOT).endsWith(PDF_EXTENSION))
                .flatMapMaybe(path -> readPdf(path).subscribeOn(Schedulers.io()), false, MAX_OPEN_FILES);
    }

    /**
     * Walks a directory tree on an I/O scheduler and emits the path of every file
     * found. Paths not yet requested downstream are buffered.
     *
     * @param directory the root of the tree
     * @return a flow of file paths
     */
    private static Flowable<Path> findFiles(final Path directory) {
        return Flowable.<Path>create(emitter -> {
            try {
                Files.walkFileTree(directory, new PdfVisitor(emitter));
                emitter.onComplete();
            } catch (final IOException e) {
                emitter.tryOnError(e);
            }
        }, BackpressureStrategy.BUFFER).subscribeOn(Schedulers.io());
    }

    /**
     * Counts the pages of one PDF file. The read is blocking and runs on the thread
     * that subscribes.
     *
     * @param path the PDF file to read
     * @return the information about the file, or an empty result if it cannot be
     *         read
     */
    private static Maybe<PdfInfo> readPdf(final Path path) {
        return Maybe.create(emitter -> {
            try (PDDocument document = Loader.loadPDF(path.toFile())) {
                emitter.onSuccess(new PdfInfo(path.toAbsolutePath(), document.getNumberOfPages()));
            } catch (final IOException e) {
                // unreadable, corrupted or encrypted PDF: skip
                emitter.onComplete();
            }
        });
    }

}
