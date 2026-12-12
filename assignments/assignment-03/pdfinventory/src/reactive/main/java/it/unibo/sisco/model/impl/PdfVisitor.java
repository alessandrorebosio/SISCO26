package it.unibo.sisco.model.impl;

import java.io.IOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;

import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;
import io.reactivex.rxjava3.core.FlowableEmitter;

/**
 * Traverses a file tree and emits the path of every file found.
 *
 * @author Enrico Bartocetti
 */
public class PdfVisitor extends SimpleFileVisitor<Path> {

    private final FlowableEmitter<Path> emitter;

    /**
     * Creates a visitor that sends discovered paths to an emitter.
     *
     * @param emitter the reactive emitter used to publish paths
     */
    @SuppressFBWarnings(
        value = "EI_EXPOSE_REP2",
        justification = "The emitter is the flow sink and must remain shared with the visitor"
    )
    public PdfVisitor(final FlowableEmitter<Path> emitter) {
        this.emitter = emitter;
    }

    /**
     * Continues directory traversal unless the flow has been cancelled.
     *
     * @param dir   the directory being visited
     * @param attrs attributes of the directory
     * @return the next traversal action
     */
    @Override
    public FileVisitResult preVisitDirectory(final Path dir, final BasicFileAttributes attrs) {
        return this.next();
    }

    /**
     * Emits the path of a visited file.
     *
     * @param path  the visited file
     * @param attrs attributes of the file
     * @return the next traversal action
     */
    @Override
    public FileVisitResult visitFile(final Path path, final BasicFileAttributes attrs) {
        this.emitter.onNext(path);
        return this.next();
    }

    /**
     * Handles a file that could not be visited by skipping it and continuing.
     *
     * @param path the file that could not be visited
     * @param exc  the exception encountered while visiting the file
     * @return the next traversal action
     */
    @Override
    public FileVisitResult visitFileFailed(final Path path, final IOException exc) {
        return this.next(); // Skip and go on
    }

    /**
     * Chooses how to go on with the traversal.
     *
     * @return {@link FileVisitResult#TERMINATE} if the flow has been cancelled,
     *         {@link FileVisitResult#CONTINUE} otherwise
     */
    private FileVisitResult next() {
        return this.emitter.isCancelled() ? FileVisitResult.TERMINATE : FileVisitResult.CONTINUE;
    }

}
