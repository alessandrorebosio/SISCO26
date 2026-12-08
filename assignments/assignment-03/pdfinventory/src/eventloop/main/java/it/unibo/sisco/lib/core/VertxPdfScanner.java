package it.unibo.sisco.lib.core;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

import io.vertx.core.Future;
import io.vertx.core.Vertx;
import io.vertx.core.file.FileSystem;
import it.unibo.sisco.lib.api.PdfFile;
import it.unibo.sisco.lib.api.PdfInventory;
import it.unibo.sisco.lib.api.PdfScanner;

/**
 * A {@link PdfScanner} based on the Vert.x event loop.
 *
 */
public final class VertxPdfScanner implements PdfScanner {

    private static final String PDF_EXTENSION = ".pdf";
    private final Vertx vertx;
    private final FileSystem fs;

    /**
     * Creates the scanner using the {@link Vertx} instance.
     *
     * @param vertx the Vert.x instance whose event loop and worker pool will be used
     */
    public VertxPdfScanner(final Vertx vertx) {
        this.vertx = Objects.requireNonNull(vertx, "vertx cannot be null");
        this.fs = vertx.fileSystem();
    }

    /**
     * Returns the PDF inventory for the given directory.
     *
     * @param directory the directory to scan
     * @return a {@link Future} that will be completed with the PDF inventory
     */
    @Override
    public Future<PdfInventory> getPdfInventory(final Path directory) {
        Objects.requireNonNull(directory, "directory cannot be null");
        return scanDirectory(directory.toAbsolutePath().normalize().toString())
                .map(PdfInventory::new);
    }

    /**
     * Scans the given directory recursively, returning a {@link Future} that will be completed
     * with a list of {@link PdfFile} objects representing the PDF files found.
     *
     * @param dirPath the path of the directory to scan
     * @return a {@link Future} that will be completed with a list of {@link PdfFile} objects
     */
    private Future<List<PdfFile>> scanDirectory(final String dirPath) {
        return fs.readDir(dirPath).compose(entries -> {
            final List<Future<List<PdfFile>>> futures = new ArrayList<>();

            for (final String entryPath : entries) {
                final Future<List<PdfFile>> entryFuture = fs.props(entryPath).compose(props -> {
                    if (props.isDirectory()) {
                        return scanDirectory(entryPath);
                    } else if (props.isRegularFile() && isPdfFile(entryPath)) {
                        return inspectPdfFile(Path.of(entryPath)).map(List::of)
                                .recover(ignored -> Future.succeededFuture(List.of()));
                    } else {
                        return Future.succeededFuture(List.of());
                    }
                });
                futures.add(entryFuture);
            }

            return Future.all(futures).map(composite -> {
                final List<PdfFile> collected = new ArrayList<>();
                for (int i = 0; i < composite.size(); i++) {
                    collected.addAll(composite.resultAt(i));
                }
                return collected;
            });
        });
    }

    /**
     * Inspects the given PDF file to determine its number of pages, returning a {@link Future}
     * that will be completed with a {@link PdfFile} object.
     *
     * @param filePath the path to the PDF file
     * @return a {@link Future} that will be completed with a {@link PdfFile} object
     */
    private Future<PdfFile> inspectPdfFile(final Path filePath) {
        return vertx.executeBlocking(() -> {
            final int pages = PageCounter.count(filePath);
            return new PdfFile(
                    filePath.toAbsolutePath(),
                    pages
            );
        });
    }

    /**
     * Checks if the given path corresponds to a PDF file based on its extension.
     *
     * @param path the path to check
     * @return true if the path ends with ".pdf" (case-insensitive), false otherwise
     */
    private static boolean isPdfFile(final String path) {
        return path.toLowerCase(Locale.ROOT).endsWith(PDF_EXTENSION);
    }
}
