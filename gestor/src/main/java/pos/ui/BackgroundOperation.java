package pos.ui;

import java.util.concurrent.*;
import java.util.function.Consumer;
import javafx.application.Platform;
import javafx.concurrent.Task;

/** One worker at a time; cancellation never releases the workspace before the worker exits. */
public final class BackgroundOperation {
    public record Outcome<T>(T value, Throwable error, boolean cancelled) { }
    private Task<?> active;
    private boolean cancellable;
    public boolean isBusy() { return active != null; }
    public boolean cancel() {
        if (!cancellable || active == null || active.isDone()) { return false; }
        return active.cancel(true);
    }
    public <T> boolean start(Task<T> task, boolean allowCancellation, Runnable starting, Consumer<Outcome<T>> completed) {
        if (!Platform.isFxApplicationThread()) { throw new IllegalStateException("Start operations on the JavaFX thread"); }
        if (active != null) { return false; }
        active = task; cancellable = allowCancellation; starting.run();
        var thread = new Thread(() -> {
            task.run();
            T value = null; Throwable error = null;
            try { value = task.get(); }
            catch (CancellationException ignored) { }
            catch (ExecutionException exception) { error = exception.getCause(); }
            catch (InterruptedException exception) { Thread.currentThread().interrupt(); error = exception; }
            if (error != null) { pos.util.AppLog.error("Falló una operación en segundo plano", error); }
            var outcome = new Outcome<>(value, error, task.isCancelled());
            Platform.runLater(() -> {
                if (active != task) { return; }
                active = null; cancellable = false; completed.accept(outcome);
            });
        }, "pos-background-operation");
        thread.setDaemon(true); thread.start(); return true;
    }
}
