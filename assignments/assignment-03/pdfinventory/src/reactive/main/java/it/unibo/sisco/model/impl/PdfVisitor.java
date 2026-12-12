package it.unibo.sisco.model.impl;

import java.io.File;
import java.io.IOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.Locale;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;

import io.reactivex.rxjava3.core.FlowableEmitter;
import it.unibo.sisco.model.api.PdfInfo;

/**
 * Traverses a file tree and emits information for readable PDF files.
 *
 * @author Enrico Bartocetti
 */
public class PdfVisitor extends SimpleFileVisitor<Path> {

    private final FlowableEmitter<PdfInfo> emitter;

    /**
     * Creates a visitor that sends discovered PDF information to an emitter.
     *
     * @param emitter the reactive emitter used to publish PDF information
     */
    PdfVisitor(final FlowableEmitter<PdfInfo> emitter) {
        this.emitter = emitter;
    }

    /**
     * Continues directory traversal unless the flow has been cancelled.
     *
     * @param dir the directory being visited
     * @param attrs attributes of the directory
     * @return the next traversal action
     */
    @Override
    public FileVisitResult preVisitDirectory(final Path dir, final BasicFileAttributes attrs) {
        return this.next();
    }

    /**
     * Checks a visited file and emits an item when it is a readable PDF.
     *
     * @param path the visited file
     * @param attrs attributes of the file
     * @return the next traversal action
     */
    @Override
    public FileVisitResult visitFile(final Path path, final BasicFileAttributes attrs) {
        if (this.emitter.isCancelled()) {
            return FileVisitResult.TERMINATE;
        }
        final File file = path.toFile();
        if (file.getName().toLowerCase(Locale.ROOT).endsWith(".pdf")) {
            try (PDDocument doc = Loader.loadPDF(file)) {
                this.emitter.onNext(new PdfInfo(path.toAbsolutePath(), doc.getNumberOfPages()));
            } catch (final IOException e) {
                // unreadable, corrupted or encrypted PDF: skip
                return this.next();
            }
        }
        return FileVisitResult.CONTINUE;
    }

    /**
     * Handles a file that could not be visited by skipping it and continuing.
     *
     * @param path the file that could not be visited
     * @param exc the exception encountered while visiting the file
     * @return the next traversal action
     */
    @Override
    public FileVisitResult visitFileFailed(final Path path, final IOException exc) {
        return this.next(); // Skip and go on
    }

    private FileVisitResult next() {
        return this.emitter.isCancelled() ? FileVisitResult.TERMINATE : FileVisitResult.CONTINUE;
    }

}
