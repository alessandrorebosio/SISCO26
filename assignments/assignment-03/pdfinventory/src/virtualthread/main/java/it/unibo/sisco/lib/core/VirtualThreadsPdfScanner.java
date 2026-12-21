package it.unibo.sisco.lib.core;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.Semaphore;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;

import com.google.common.base.Preconditions;

import it.unibo.sisco.lib.api.PdfInfo;
import it.unibo.sisco.lib.api.PdfScanner;

/**
 * A {@link PdfScanner} based on virtual threads.
 *
 * <p>
 * Each call to {@link #getPdfInventory(Path)} runs in a new virtual thread,
 * which walks the directory tree and starts one more virtual thread for every
 * PDF file found. Each of these threads counts the pages of its file with
 * ordinary blocking code. On Java 21 most file operations keep the carrier
 * thread busy while they wait, and the JDK may temporarily add carriers to
 * make up for it (JEP 444).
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
     * The future completes exceptionally with a {@link CompletionException},
     * whose cause is the {@link IOException}, if the directory cannot be
     * listed. Unreadable subdirectories are skipped.
     *
     * @throws NullPointerException if {@code directory} is {@code null}
     */
    @Override
    public CompletableFuture<List<PdfInfo>> getPdfInventory(final Path directory) {
        Preconditions.checkNotNull(directory, "directory must not be null");
        return CompletableFuture.supplyAsync(() -> {
            try {
                return scan(directory.toAbsolutePath().normalize());
            } catch (final IOException e) {
                // not wrapped again by CompletableFuture: join() throws it with e as cause
                throw new CompletionException(e);
            }
        }, Thread::startVirtualThread);
    }

    /**
     * Finds the PDF files of the tree and reads them in parallel, one virtual
     * thread each. Every read is started before waiting for the first one, then
     * {@code join} waits for each of them in turn. Subdirectories and files that
     * cannot be accessed are skipped.
     *
     * @param directory the root of the tree
     * @return the PDF files that could be read
     * @throws IOException if the directory cannot be listed
     */
    private List<PdfInfo> scan(final Path directory) throws IOException {
        final List<CompletableFuture<Optional<PdfInfo>>> reads = new ArrayList<>();
        Files.walkFileTree(directory, new PdfFinder(directory, pdf -> reads.add(startRead(pdf))));
        return reads.stream().map(CompletableFuture::join).flatMap(Optional::stream).toList();
    }

    /**
     * Starts reading one file in a new virtual thread.
     *
     * @param file the PDF file to read
     * @return the future result of the read, empty if it fails
     */
    private CompletableFuture<Optional<PdfInfo>> startRead(final Path file) {
        return CompletableFuture.supplyAsync(() -> read(file), Thread::startVirtualThread)
                // PDFBox can also fail with unchecked exceptions on damaged files
                .exceptionally(error -> Optional.empty());
    }

    /**
     * Counts the pages of one file, holding a permit of {@link #openFiles} while it
     * is open.
     *
     * @param file the PDF file to read
     * @return the file with its pages, or empty if it is not a valid PDF
     */
    private Optional<PdfInfo> read(final Path file) {
        this.openFiles.acquireUninterruptibly();
        try (PDDocument document = Loader.loadPDF(file.toFile())) {
            return Optional.of(new PdfInfo(file, document.getNumberOfPages()));
        } catch (final IOException e) {
            return Optional.empty();
        } finally {
            this.openFiles.release();
        }
    }
}
