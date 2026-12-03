package com.werabe.inventory.desktop.util;

import com.werabe.inventory.desktop.api.ApiException;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import java.awt.Component;
import java.awt.Cursor;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

/**
 * Executes REST API calls off the Swing Event Dispatch Thread (EDT)
 * and surfaces errors cleanly to the user without leaking stack traces.
 */
public final class SwingWorkerHelper {

    @FunctionalInterface
    public interface ApiSupplier<T> {
        T get() throws ApiException;
    }

    private SwingWorkerHelper() {}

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
