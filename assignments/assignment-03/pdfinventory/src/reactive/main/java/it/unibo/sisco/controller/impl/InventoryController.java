package it.unibo.sisco.controller.impl;

import java.io.File;
import java.util.concurrent.TimeUnit;

import com.google.common.base.Preconditions;

import io.reactivex.rxjava3.disposables.Disposable;
import it.unibo.sisco.controller.api.Controller;
import it.unibo.sisco.model.api.PdfInventoryLibrary;
import it.unibo.sisco.view.api.PdfInventoryView;

/**
 * Connects reactive inventory requests and results to the inventory view.
 */
public class InventoryController implements Controller {

    private static final int BATCH_MAX_SIZE = 50;
    private static final int BATCH_MAX_MILLIS = 200;

    private final PdfInventoryLibrary inventory;
    private final PdfInventoryView view;
    private Disposable currentSearch;
    private boolean subscribed;

    /**
     * Creates a controller for the given inventory library and view.
     *
     * @param inventory the library used to search for PDF files
     * @param view the view that exposes requests and receives search updates
     */
    public InventoryController(final PdfInventoryLibrary inventory, final PdfInventoryView view) {
        Preconditions.checkNotNull(inventory);
        Preconditions.checkNotNull(view);
        this.inventory = inventory;
        this.view = view;
    }

    /**
     * Subscribes to the view's search requests and result controls.
     */
    @Override
    public synchronized void subscribe() {
        Preconditions.checkState(!this.subscribed, "Controller already subscribed");
        this.subscribed = true;
        this.view.getStartRequests().subscribe(
            this::startSearch,
            error -> this.view.showError(error.getMessage())
        );
        this.view.getStopRequests().subscribe(
            x -> this.stopSearch(),
            error -> this.view.showError(error.getMessage())
        );
    }

    /**
     * Starts a search, batching emitted results before updating the view.
     *
     * @param directory the directory to search
     */
    @Override
    public synchronized void startSearch(final File directory) {
        this.stopSearch();
        this.view.resetView();
        this.view.notifyStarted();
        this.currentSearch = this.inventory.getPdfInventory(directory)
            .buffer(BATCH_MAX_MILLIS, TimeUnit.MILLISECONDS, BATCH_MAX_SIZE)
            .filter(batch -> !batch.isEmpty())
            .subscribe(
                this.view::addPdfItems,
                error -> this.view.showError(error.getMessage()),
                this.view::notifyCompleted
            );
    }

    /**
     * Stops the active search and updates the view.
     */
    @Override
    public synchronized void stopSearch() {
        if (this.currentSearch != null && !this.currentSearch.isDisposed()) {
            this.currentSearch.dispose();
            this.view.notifyStopped();
        }
    }
}
