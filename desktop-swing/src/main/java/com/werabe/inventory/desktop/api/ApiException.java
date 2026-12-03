package com.werabe.inventory.desktop.api;

/**
 * Typed REST exception presenting clean, user-friendly messages without exposing raw stack traces.
 */
public class ApiException extends Exception {

    private final int statusCode;
    private final boolean networkError;

    public ApiException(String userMessage, int statusCode, boolean networkError, Throwable cause) {
        super(userMessage, cause);
        this.statusCode = statusCode;
        this.networkError = networkError;
    }

    public ApiException(String userMessage, int statusCode) {
        this(userMessage, statusCode, false, null);
    }

    public int getStatusCode() {
        return statusCode;
    }

    public boolean isNetworkError() {
        return networkError;
    }

    public boolean isUnauthorized() {
        return statusCode == 401;
    }

    public boolean isForbidden() {
        return statusCode == 403;
    }
}
