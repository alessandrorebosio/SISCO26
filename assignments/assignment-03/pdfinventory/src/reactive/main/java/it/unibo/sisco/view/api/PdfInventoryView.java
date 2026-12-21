package it.unibo.sisco.view.api;

import io.reactivex.rxjava3.core.Observable;
import it.unibo.sisco.model.api.PdfInfo;

import java.io.File;
import java.util.List;

/**
 * Defines the user interface events and updates for the PDF inventory.
 *
 * @author Enrico Bartocetti
 */
public interface PdfInventoryView {

    /**
     * Gets the observable stream of directory search requests.
     *
     * @return the start-search requests
     */
    Observable<File> getStartRequests();

    /**
     * Gets the observable stream of stop-search requests.
     *
     * @return the stop-search requests
     */
    Observable<Object> getStopRequests();

    /**
     * Clears all displayed PDF inventory results.
     */
    void resetView();

    /**
     * Adds one PDF item to the view.
     *
     * @param info information about the PDF file
     */
    void addPdfItem(PdfInfo info);

    /**
     * Adds a batch of PDF items to the view.
     *
     * @param items PDF information to display
     */
    void addPdfItems(List<PdfInfo> items);

    /**
     * Updates the view when a search starts.
     */
    void notifyStarted();

    /**
     * Updates the view when a search completes.
     */
    void notifyCompleted();

    /**
     * Updates the view when a search is stopped.
     */
    void notifyStopped();

    /**
     * Displays an inventory search error.
     *
     * @param errorMessage the error message to display
     */
    void showError(String errorMessage);
}
