package it.unibo.sisco;

import it.unibo.sisco.controller.api.Controller;
import it.unibo.sisco.controller.impl.InventoryController;
import it.unibo.sisco.model.api.PdfInventoryLibrary;
import it.unibo.sisco.model.impl.MyPdfInventoryLibrary;
import it.unibo.sisco.view.api.PdfInventoryView;
import it.unibo.sisco.view.impl.SwingPdfInventoryView;

/**
 * Entry point of the reactive version of the inventory.
 */
public final class Main {

    private Main() {
    }

    /**
     * Starts the program.
     *
     * @param args the command-line arguments, currently unused
     */
    public static void main(final String[] args) {
        final PdfInventoryView view = new SwingPdfInventoryView();
        final PdfInventoryLibrary library = new MyPdfInventoryLibrary();
        final Controller controller = new InventoryController(library, view);
        controller.subscribe();
    }
}
