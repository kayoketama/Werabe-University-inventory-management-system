package com.werabe.inventory.desktop.util;

import java.math.BigDecimal;

/**
 * Reusable form input validation helpers for Swing dialogs and panels.
 */
public final class InputValidator {

    private InputValidator() {}

    public static String requireNonBlank(String value, String fieldName) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(fieldName + " is required.");
        }
        return value.trim();
    }

    public static int parseNonNegativeInt(String raw, String fieldName) {
        try {
            int val = Integer.parseInt(requireNonBlank(raw, fieldName));
            if (val < 0) {
                throw new IllegalArgumentException(fieldName + " cannot be negative.");
            }
            return val;
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(fieldName + " must be a whole number.");
        }
    }

    public static int parsePositiveInt(String raw, String fieldName) {
        int val = parseNonNegativeInt(raw, fieldName);
        if (val <= 0) {
            throw new IllegalArgumentException(fieldName + " must be greater than zero.");
        }
        return val;
    }

    public static BigDecimal parseNonNegativeDecimal(String raw, String fieldName) {
        try {
            BigDecimal val = new BigDecimal(requireNonBlank(raw, fieldName));
            if (val.compareTo(BigDecimal.ZERO) < 0) {
                throw new IllegalArgumentException(fieldName + " cannot be negative.");
            }
            return val;
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(fieldName + " must be a valid numeric amount.");
        }
    }
}
