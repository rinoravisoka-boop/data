package provimet.gui;

import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

import javafx.concurrent.Task;

/**
 * E vetmja rrugë nga ndërfaqja te rrjeti. Thirrja TCP kryhet në një thread tjetër (Task),
 * ndërsa rezultati kthehet në JavaFX Application Thread, që dritarja të mos ngrijë.
 */
final class Background {

    private static final AtomicInteger COUNT = new AtomicInteger();
    private static final ExecutorService POOL = Executors.newCachedThreadPool(work -> {
        Thread thread = new Thread(work, "gui-network-" + COUNT.incrementAndGet());
        thread.setDaemon(true);
        return thread;
    });

    private Background() {
    }

    static <T> void run(Callable<T> work, Consumer<T> onResult, Consumer<String> onError) {
        Task<T> task = new Task<>() {
            @Override
            protected T call() throws Exception {
                return work.call();
            }
        };
        task.setOnSucceeded(e -> onResult.accept(task.getValue()));
        task.setOnFailed(e -> {
            String message = task.getException().getMessage();
            onError.accept(message == null ? "Kërkesa nuk u krye" : message);
        });
        POOL.execute(task);
    }
}
