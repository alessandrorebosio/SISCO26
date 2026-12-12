package it.unibo.sisco.controller.impl;

import java.io.File;
import java.util.concurrent.TimeUnit;

import com.google.common.base.Preconditions;

import io.reactivex.rxjava3.disposables.CompositeDisposable;
import io.reactivex.rxjava3.disposables.Disposable;
import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;
import it.unibo.sisco.controller.api.Controller;
import it.unibo.sisco.model.api.PdfInventoryLibrary;
import it.unibo.sisco.view.api.PdfInventoryView;

/**
 * Connects reactive inventory requests and results to the inventory view.
 *
 * @author Enrico Bartocetti
 */
public class InventoryController implements Controller {

    private static final int BATCH_MAX_SIZE = 50;
    private static final int BATCH_MAX_MILLIS = 200;

    private final PdfInventoryLibrary inventory;
    private final PdfInventoryView view;
    private Disposable currentSearch;
    private final CompositeDisposable subscriptions = new CompositeDisposable();

    /**
     * Creates a controller for the given inventory library and view.
     *
     * @param inventory the library used to search for PDF files
     * @param view the view that exposes requests and receives search updates
     */
    @SuppressFBWarnings(
        value = "EI_EXPOSE_REP2",
        justification = "The view is a dependency whose public methods are intentionally used by the controller"
    )
    public InventoryController(final PdfInventoryLibrary inventory, final PdfInventoryView view) {
        this.inventory = Preconditions.checkNotNull(inventory);
        this.view = Preconditions.checkNotNull(view);
    }

    /**
     * Subscribes to the view's search requests and result controls.
     */
    @Override
    public synchronized void subscribe() {
        Preconditions.checkState(this.subscriptions.size() == 0, "Controller already subscribed");
        this.subscriptions.add(this.view.getStartRequests().subscribe(
            this::startSearch,
            error -> this.view.showError(error.getMessage())
        ));
        this.subscriptions.add(this.view.getStopRequests().subscribe(
            x -> this.stopSearch(),
            error -> this.view.showError(error.getMessage())
        ));
    }

    /**
     * Starts a search, batching emitted results before updating the view.
     *
     * @param directory the directory to search
     */
    private synchronized void startSearch(final File directory) {
        this.stopSearch();
        this.view.resetView();
        this.view.notifyStarted();
        this.currentSearch = this.inventory.getPdfInventory(directory)
            .buffer(BATCH_MAX_MILLIS, TimeUnit.MILLISECONDS, BATCH_MAX_SIZE)
            .filter(batch -> !batch.isEmpty())
            .subscribe(
                this.view::addPdfItems,
                error -> {
                    this.view.showError(String.valueOf(error.getMessage()));
                    this.view.notifyCompleted();
                },
                this.view::notifyCompleted
            );
    }

    /**
     * Stops the active search and updates the view.
     */
    private synchronized void stopSearch() {
        if (this.currentSearch != null && !this.currentSearch.isDisposed()) {
            this.currentSearch.dispose();
            this.view.notifyStopped();
        }
    }
}
