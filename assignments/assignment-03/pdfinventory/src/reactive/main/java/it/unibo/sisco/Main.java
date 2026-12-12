package it.unibo.sisco;

import it.unibo.sisco.controller.impl.InventoryController;
import it.unibo.sisco.model.impl.MyPdfInventoryLibrary;
import it.unibo.sisco.view.impl.SwingPdfInventoryView;

/**
 * Entry point of the reactive version of the inventory.
 *
 * @author Enrico Bartocetti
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
        new InventoryController(
            new MyPdfInventoryLibrary(),
            new SwingPdfInventoryView()
        ).subscribe();
    }
}
