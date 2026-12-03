package it.unibo.sisco.lib.core;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.Semaphore;
import java.util.stream.Stream;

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

    private final PageCounter pageCounter;
    private final Semaphore openFiles;

    /**
     * Creates a scanner that counts the pages with Apache PDFBox.
     *
     * @param maxOpenFiles the most PDF files open at the same time
     * @throws IllegalArgumentException if {@code maxOpenFiles} is not positive
     */
    public VirtualThreadsPdfScanner(final int maxOpenFiles) {
        this(file -> {
            try (PDDocument document = Loader.loadPDF(file.toFile())) {
                return document.getNumberOfPages();
            }
        }, maxOpenFiles);
    }

    /**
     * Creates a scanner that counts the pages with the given counter, for example a
     * fake one in the tests.
     *
     * @param pageCounter  counts the pages of one PDF file
     * @param maxOpenFiles the most PDF files open at the same time
     * @throws NullPointerException     if {@code pageCounter} is {@code null}
     * @throws IllegalArgumentException if {@code maxOpenFiles} is not positive
     */
    VirtualThreadsPdfScanner(final PageCounter pageCounter, final int maxOpenFiles) {
        Preconditions.checkArgument(maxOpenFiles > 0, "maxOpenFiles must be positive");
        this.pageCounter = Preconditions.checkNotNull(pageCounter, "pageCounter must not be null");
        this.openFiles = new Semaphore(maxOpenFiles);
    }

    /**
     * {@inheritDoc}
     *
     * <p>
     * The future completes exceptionally with an {@link UncheckedIOException} if
     * the directory, or one of its subdirectories, cannot be listed.
     *
     * @throws NullPointerException if {@code directory} is {@code null}
     */
    @Override
    public CompletableFuture<PdfInventory> getPdfInventory(final Path directory) {
        Preconditions.checkNotNull(directory, "directory must not be null");
        return CompletableFuture.supplyAsync(() -> new PdfInventory(scan(directory)), Thread::startVirtualThread);
    }

    /**
     * Finds the PDF files of the tree and reads them in parallel, one virtual
     * thread each. Every read is started before waiting for the first one; closing
     * the executor waits for all of them.
     *
     * @param directory the root of the tree
     * @return the PDF files that could be read
     */
    private List<PdfFile> scan(final Path directory) {
        final List<Future<Optional<PdfFile>>> reads;
        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();
                Stream<Path> pdfs = Files.find(directory, Integer.MAX_VALUE,
                        (path, attributes) -> attributes.isRegularFile()
                                && path.toString().toLowerCase(Locale.ROOT).endsWith(".pdf"))) {
            reads = pdfs.map(pdf -> executor.submit(() -> read(pdf))).toList();
        } catch (final IOException e) {
            throw new UncheckedIOException(e);
        }
        // Closing the executor has waited for every read, so each result is already
        // there.
        return reads.stream().flatMap(read -> read.resultNow().stream()).toList();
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
        try {
            return Optional.of(new PdfFile(file, pageCounter.count(file)));
        } catch (final IOException e) {
            return Optional.empty();
        } finally {
            this.openFiles.release();
        }
    }
}
