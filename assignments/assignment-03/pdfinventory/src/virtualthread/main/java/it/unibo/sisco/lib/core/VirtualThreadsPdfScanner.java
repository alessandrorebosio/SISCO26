package it.unibo.sisco.lib.core;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Semaphore;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;

import com.google.common.base.Preconditions;

import it.unibo.sisco.lib.api.PdfFile;
import it.unibo.sisco.lib.api.PdfInventory;
import it.unibo.sisco.lib.api.PdfScanner;

/**
 * A {@link PdfScanner} based on virtual threads.
 *
 * <p>
 * Each call to {@link #getPdfInventory(Path)} runs in a new virtual thread,
 * which walks the directory tree and starts one more virtual thread for every
 * PDF file found. Each of these threads counts the pages of its file with
 * ordinary blocking code: when it waits for the disk, only the virtual thread
 * is suspended, and its carrier thread goes on running the others.
 *
 * <p>
 * A {@link Semaphore} bounds how many files are open at the same time, since
 * threads are cheap but file descriptors and memory for the parsed documents
 * are not. The semaphore is shared by all the calls on the same scanner.
 *
 * <p>
 * Files that cannot be read as PDF documents are left out of the inventory.
 *
 * @author Alessandro Rebosio
 */
public final class VirtualThreadsPdfScanner implements PdfScanner {

    private static final String PDF_EXTENSION = ".pdf";

    private final Semaphore openFiles;

    /**
     * Creates a scanner that counts the pages with Apache PDFBox.
     *
     * @param maxOpenFiles the most PDF files open at the same time
     * @throws IllegalArgumentException if {@code maxOpenFiles} is not positive
     */
    public VirtualThreadsPdfScanner(final int maxOpenFiles) {
        Preconditions.checkArgument(maxOpenFiles > 0, "maxOpenFiles must be positive");
        this.openFiles = new Semaphore(maxOpenFiles);
    }

    /**
     * {@inheritDoc}
     *
     * <p>
     * The future completes exceptionally with an {@link UncheckedIOException} if
     * the directory cannot be listed. Unreadable subdirectories are skipped.
     *
     * @throws NullPointerException if {@code directory} is {@code null}
     */
    @Override
    public CompletableFuture<PdfInventory> getPdfInventory(final Path directory) {
        Preconditions.checkNotNull(directory, "directory must not be null");
        final Path root = directory.toAbsolutePath().normalize();
        return CompletableFuture.supplyAsync(() -> new PdfInventory(scan(root)), Thread::startVirtualThread);
    }

    /**
     * Finds the PDF files of the tree and reads them in parallel, one virtual
     * thread each. Every read is started before waiting for the first one, then
     * {@code join} waits for each of them in turn. Subdirectories and files that
     * cannot be accessed are skipped.
     *
     * @param directory the root of the tree
     * @return the PDF files that could be read
     */
    private List<PdfFile> scan(final Path directory) {
        final List<CompletableFuture<Optional<PdfFile>>> reads = new ArrayList<>();
        try {
            Files.walkFileTree(directory, new SimpleFileVisitor<>() {
                @Override
                public FileVisitResult visitFile(final Path file, final BasicFileAttributes attributes) {
                    if (attributes.isRegularFile()
                            && file.toString().toLowerCase(Locale.ROOT).endsWith(PDF_EXTENSION)) {
                        reads.add(CompletableFuture.supplyAsync(() -> read(file), Thread::startVirtualThread)
                                // PDFBox can also fail with unchecked exceptions on damaged files
                                .exceptionally(error -> Optional.empty()));
                    }
                    return FileVisitResult.CONTINUE;
                }

                @Override
                public FileVisitResult visitFileFailed(final Path file, final IOException error) throws IOException {
                    return skipUnlessRoot(directory, file, error);
                }

                @Override
                public FileVisitResult postVisitDirectory(final Path dir, final IOException error)
                        throws IOException {
                    return error == null ? FileVisitResult.CONTINUE : skipUnlessRoot(directory, dir, error);
                }
            });
        } catch (final IOException e) {
            throw new UncheckedIOException(e);
        }
        return reads.stream().map(CompletableFuture::join).flatMap(Optional::stream).toList();
    }

    private static FileVisitResult skipUnlessRoot(final Path root, final Path failed, final IOException error)
            throws IOException {
        if (failed.equals(root)) {
            throw error;
        }
        return FileVisitResult.CONTINUE;
    }

    /**
     * Counts the pages of one file, holding a permit of {@link #openFiles} while it
     * is open.
     *
     * @param file the PDF file to read
     * @return the file with its pages, or empty if it is not a valid PDF
     */
    private Optional<PdfFile> read(final Path file) {
        this.openFiles.acquireUninterruptibly();
        try (PDDocument document = Loader.loadPDF(file.toFile())) {
            return Optional.of(new PdfFile(file, document.getNumberOfPages()));
        } catch (final IOException e) {
            return Optional.empty();
        } finally {
            this.openFiles.release();
        }
    }
}
