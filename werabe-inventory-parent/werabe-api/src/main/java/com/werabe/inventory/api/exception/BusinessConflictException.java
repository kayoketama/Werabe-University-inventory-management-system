package com.werabe.inventory.api.exception;

/**
 * API translation for existing core state-conflict failures such as
 * insufficient stock or an already-returned issued item.
 */
public class BusinessConflictException extends RuntimeException {

    public BusinessConflictException(String message) {
        super(message);
    }
}
