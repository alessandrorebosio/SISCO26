package it.unibo.sisco;

import io.reactivex.rxjava3.core.Flowable;

/**
 * Entry point of the reactive version of the inventory.
 *
 * <p>For now it only emits one item with RxJava and prints it, to show that the subproject builds and runs.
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
        Flowable.just("reactive: hello from RxJava")
            .blockingSubscribe(System.out::println);
    }
}
