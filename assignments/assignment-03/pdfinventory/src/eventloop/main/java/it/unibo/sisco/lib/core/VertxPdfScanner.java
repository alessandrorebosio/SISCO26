package it.unibo.sisco.lib.core;

import java.nio.file.Path;

import io.vertx.core.Future;
import it.unibo.sisco.lib.api.PdfInventory;
import it.unibo.sisco.lib.api.PdfScanner;

/**
 * A {@link PdfScanner} based on the Vert.x event loop.
 *
 * @author Alessandro Rebosio
 */
public final class VertxPdfScanner implements PdfScanner {

    /**
     * Creates the scanner.
     */
    public VertxPdfScanner() {
        // to be implemented
    }

    @Override
    public Future<PdfInventory> getPdfInventory(final Path directory) {
        throw new UnsupportedOperationException("not implemented yet");
    }
}
