package com.werabe.inventory.desktop.util;

import com.werabe.inventory.desktop.api.ApiException;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import java.awt.Component;
import java.awt.Cursor;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

/**
 * Executes REST API calls off the Swing Event Dispatch Thread (EDT),
 * provides a shared bounded daemon executor for parallel requests,
 * and surfaces errors cleanly to the user without leaking stack traces.
 */
public final class SwingWorkerHelper {

    @FunctionalInterface
    public interface ApiSupplier<T> {
        T get() throws ApiException;
    }

    private static final AtomicInteger THREAD_COUNTER = new AtomicInteger(1);
    private static final ExecutorService IO_EXECUTOR = Executors.newFixedThreadPool(
            Math.min(8, Math.max(4, Runtime.getRuntime().availableProcessors())),
            runnable -> {
                Thread t = new Thread(runnable, "werabe-api-worker-" + THREAD_COUNTER.getAndIncrement());
                t.setDaemon(true);
                return t;
            }
    );

    private SwingWorkerHelper() {}

    public static ExecutorService executor() {
        return IO_EXECUTOR;
    }

    public static <T> CompletableFuture<T> supplyAsync(ApiSupplier<T> supplier) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                return supplier.get();
            } catch (ApiException ex) {
                throw new CompletionException(ex);
            }
        }, IO_EXECUTOR);
    }

    public static <T> CompletableFuture<List<T>> safeListAsync(ApiSupplier<List<T>> supplier) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                List<T> result = supplier.get();
                return result == null ? List.of() : result;
            } catch (ApiException ex) {
                if (ex.getStatusCode() == 403 || ex.getStatusCode() == 404 || ex.getStatusCode() == 405) {
                    return List.of();
                }
                throw new CompletionException(ex);
            }
        }, IO_EXECUTOR);
    }

    public static <T> T await(CompletableFuture<T> future) throws ApiException {
        try {
            return future.join();
        } catch (CompletionException ex) {
            Throwable cause = ex.getCause();
            if (cause instanceof ApiException apiEx) {
                throw apiEx;
            }
            throw new ApiException(
                    cause != null && cause.getMessage() != null ? cause.getMessage() : "Unexpected API execution failure.",
                    0,
                    false,
                    cause
            );
        }
    }

    public static <T> void execute(
            Component owner,
            ApiSupplier<T> task,
            Consumer<T> onSuccess,
            Consumer<String> onError
    ) {
        Component root = owner != null ? SwingUtilities.getWindowAncestor(owner) : null;
        if (root == null) {
            root = owner;
        }
        final Component cursorTarget = root;
        if (cursorTarget != null) {
            cursorTarget.setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        }

        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws Exception {
                return task.get();
            }

            @Override
            protected void done() {
                if (cursorTarget != null) {
                    cursorTarget.setCursor(Cursor.getDefaultCursor());
                }
                try {
                    T result = get();
                    if (onSuccess != null) {
                        onSuccess.accept(result);
                    }
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    handleError("Operation was interrupted.", owner, onError);
                } catch (ExecutionException ex) {
                    Throwable cause = ex.getCause();
                    String message;
                    if (cause instanceof ApiException apiEx) {
                        message = apiEx.getMessage();
                    } else if (cause != null && cause.getMessage() != null && !cause.getMessage().isBlank()) {
                        message = cause.getMessage();
                    } else {
                        message = "An unexpected error occurred while communicating with the server.";
                    }
                    handleError(message, owner, onError);
                }
            }
        }.execute();
    }

    private static void handleError(String message, Component owner, Consumer<String> onError) {
        if (onError != null) {
            onError.accept(message);
        } else {
            JOptionPane.showMessageDialog(
                    owner,
                    message,
                    "Werabe University Inventory System",
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }
}
