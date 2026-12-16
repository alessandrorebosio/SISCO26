package it.unibo.sisco.lib.core;

import java.io.IOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.Locale;
import java.util.function.Consumer;

import com.google.common.base.Preconditions;

/**
 * Visits a directory tree and passes on every PDF file found. Subdirectories and
 * files that cannot be accessed are skipped, symbolic links are not followed.
 *
 * @author Alessandro Rebosio
 */
final class PdfFinder extends SimpleFileVisitor<Path> {

    private static final String PDF_EXTENSION = ".pdf";

    private final Path root;
    private final Consumer<Path> onPdf;

    /**
     * Creates a finder for one visit.
     *
     * @param root  the directory where the visit starts
     * @param onPdf receives each PDF file found
     * @throws NullPointerException if an argument is {@code null}
     */
    PdfFinder(final Path root, final Consumer<Path> onPdf) {
        this.root = Preconditions.checkNotNull(root, "root must not be null");
        this.onPdf = Preconditions.checkNotNull(onPdf, "onPdf must not be null");
    }

    /**
     * Passes on the file if it is a regular file with the PDF extension.
     *
     * @param file       the visited file
     * @param attributes attributes of the file
     * @return {@link FileVisitResult#CONTINUE}
     */
    @Override
    public FileVisitResult visitFile(final Path file, final BasicFileAttributes attributes) {
        if (attributes.isRegularFile() && file.toString().toLowerCase(Locale.ROOT).endsWith(PDF_EXTENSION)) {
            this.onPdf.accept(file);
        }
        return FileVisitResult.CONTINUE;
    }

    /**
     * Skips a file or directory that cannot be accessed.
     *
     * @param file  the path that could not be visited
     * @param error why it could not be visited
     * @return {@link FileVisitResult#CONTINUE}
     * @throws IOException if the path is the starting directory
     */
    @Override
    public FileVisitResult visitFileFailed(final Path file, final IOException error) throws IOException {
        if (file.equals(this.root)) {
            throw error;
        }
        return FileVisitResult.CONTINUE;
    }

    /**
     * Skips a directory whose listing failed part way through.
     *
     * @param dir   the directory just visited
     * @param error why the listing failed, or {@code null} if it did not
     * @return {@link FileVisitResult#CONTINUE}
     * @throws IOException if the listing of the starting directory failed
     */
    @Override
    public FileVisitResult postVisitDirectory(final Path dir, final IOException error) throws IOException {
        return error == null ? FileVisitResult.CONTINUE : this.visitFileFailed(dir, error);
    }
}
