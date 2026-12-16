package hris.ui.components;

import java.util.concurrent.Callable;
import java.util.function.Consumer;
import javax.swing.SwingWorker;

/**
 * Lightweight SwingWorker helper to keep database calls off the Event Dispatch Thread.
 */
public final class AsyncRunner {

    private AsyncRunner() {}

    public static <T> void run(Callable<T> task, Consumer<T> onSuccess, Consumer<Exception> onError) {
        new SwingWorker<T, Void>() {
            private Exception error;

            @Override
            protected T doInBackground() {
                try {
                    return task.call();
                } catch (Exception ex) {
                    this.error = ex;
                    return null;
                }
            }

            @Override
            protected void done() {
                if (error != null) {
                    if (onError != null) onError.accept(error);
                    return;
                }
                try {
                    T result = get();
                    if (onSuccess != null) onSuccess.accept(result);
                } catch (Exception ex) {
                    if (onError != null) onError.accept(ex);
                }
            }
        }.execute();
    }
}
