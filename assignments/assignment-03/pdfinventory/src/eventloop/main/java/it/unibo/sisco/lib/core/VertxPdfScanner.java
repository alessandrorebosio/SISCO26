package it.unibo.sisco.lib.core;

import java.io.File;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;

import com.google.common.base.Preconditions;

import io.vertx.core.Future;
import io.vertx.core.Vertx;
import io.vertx.core.file.FileProps;
import io.vertx.core.file.FileSystem;
import it.unibo.sisco.lib.api.PdfFile;
import it.unibo.sisco.lib.api.PdfInventory;
import it.unibo.sisco.lib.api.PdfScanner;

/**
 * A {@link PdfScanner} based on the Vert.x event loop.
 *
 * @author Matteo Monari
 */
public final class VertxPdfScanner implements PdfScanner {

    private static final String PDF_EXTENSION = ".pdf";

    private final Vertx vertx;
    private final FileSystem fs;

    /**
     * Creates the scanner using the {@link Vertx} instance.
     *
     * @param vertx the Vert.x instance whose event loop and worker pool will be
     *              used
     */
    public VertxPdfScanner(final Vertx vertx) {
        this.vertx = Preconditions.checkNotNull(vertx, "Vertx cannot be null");
        this.fs = vertx.fileSystem();
    }

    /**
     * Returns the PDF inventory for the given directory. Subdirectories and files
     * that cannot be accessed or read are skipped.
     *
     * @param directory the directory to scan
     * @return a {@link Future} that will be completed with the PDF inventory, or
     *         fail if {@code directory} cannot be listed
     * @throws NullPointerException if {@code directory} is {@code null}
     */
    @Override
    public Future<PdfInventory> getPdfInventory(final Path directory) {
        Preconditions.checkNotNull(directory, "directory cannot be null");
        final String root = directory.toAbsolutePath().normalize().toString();
        // the same canonical form that readDir uses for the entries, see scanDirectory
        return vertx.executeBlocking(() -> new File(root).getCanonicalPath())
                .compose(this::scanDirectory)
                .map(PdfInventory::new);
    }

    /**
     * Scans the given directory recursively, returning a {@link Future} that will
     * be completed with a list of {@link PdfFile} objects representing the PDF
     * files found. An entry that fails, subdirectories included, contributes no
     * files; the future fails only if {@code dirPath} itself cannot be listed.
     *
     * @param dirPath the path of the directory to scan
     * @return a {@link Future} that will be completed with a list of
     *         {@link PdfFile} objects
     */
    private Future<List<PdfFile>> scanDirectory(final String dirPath) {
        return fs.readDir(dirPath).compose(entries -> {
            final List<Future<List<PdfFile>>> futures = entries.stream()
                    // readDir resolves symbolic links: a target outside this directory is a
                    // link, which is not followed, and a target inside it is listed twice
                    .filter(path -> Path.of(dirPath).equals(Path.of(path).getParent()))
                    .distinct()
                    .map(path -> fs.props(path)
                            .compose(props -> inspectEntry(path, props))
                            // unreadable entry or subdirectory: skip
                            .recover(err -> Future.succeededFuture(List.of())))
                    .toList();

            return Future.all(futures).map(ignored -> futures.stream()
                    .flatMap(f -> f.result().stream())
                    .toList());
        });
    }

    /**
     * Inspects one directory entry and recursively scans directories or inspects
     * regular PDF files. Entries that are neither directories nor PDF files are
     * ignored.
     *
     * @param path  the path of the entry to inspect
     * @param props the file properties of the entry
     * @return a {@link Future} completed with the PDF files found in the entry
     */
    private Future<List<PdfFile>> inspectEntry(final String path, final FileProps props) {
        if (props.isDirectory()) {
            return scanDirectory(path);
        }
        if (props.isRegularFile() && path.toLowerCase(Locale.ROOT).endsWith(PDF_EXTENSION)) {
            return inspectPdfFile(Path.of(path)).map(List::of);
        }
        return Future.succeededFuture(List.of());
    }

    /**
     * Inspects the given PDF file to determine its number of pages, returning a
     * {@link Future} that will be completed with a {@link PdfFile} object. The
     * blocking read runs on the worker pool without ordering, so several files
     * are read at the same time, up to the size of the pool.
     *
     * @param filePath the path to the PDF file
     * @return a {@link Future} that will be completed with a {@link PdfFile} object
     */
    private Future<PdfFile> inspectPdfFile(final Path filePath) {
        return vertx.executeBlocking(() -> {
            try (PDDocument document = Loader.loadPDF(filePath.toFile())) {
                return new PdfFile(filePath.toAbsolutePath(), document.getNumberOfPages());
            }
        }, false);
    }
}
