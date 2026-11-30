package com.werabe.inventory.api.exception;

public record ApiError(int status, String error, String message) {
}
