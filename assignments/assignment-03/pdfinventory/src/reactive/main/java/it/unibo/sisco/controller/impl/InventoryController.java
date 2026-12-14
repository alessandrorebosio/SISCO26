package it.unibo.sisco.controller.impl;

import java.io.File;
import java.util.concurrent.TimeUnit;

import com.google.common.base.Preconditions;

import io.reactivex.rxjava3.core.BackpressureStrategy;
import io.reactivex.rxjava3.core.Completable;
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
    private Disposable subscription;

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
        Preconditions.checkState(this.subscription == null, "Controller already subscribed");
        this.subscription = this.view.getStartRequests()
            .switchMapCompletable(this::search)
            .subscribe(
                () -> { },
                error -> this.view.showError(String.valueOf(error.getMessage()))
            );
    }

    private Completable search(final File directory) {
        return this.inventory.getPdfInventory(directory)
            .doOnSubscribe(s -> {
                this.view.resetView();
                this.view.notifyStarted();
            })
            .buffer(BATCH_MAX_MILLIS, TimeUnit.MILLISECONDS, BATCH_MAX_SIZE)
            .filter(batch -> !batch.isEmpty())
            .doOnComplete(this.view::notifyCompleted)
            .doOnError(error -> {
                this.view.showError(String.valueOf(error.getMessage()));
                this.view.notifyCompleted();
            })
            .onErrorComplete()
            .takeUntil(this.view.getStopRequests()
                .doOnNext(x -> this.view.notifyStopped())
                .toFlowable(BackpressureStrategy.LATEST))
            .doOnNext(this.view::addPdfItems)
            .ignoreElements();
    }
}
