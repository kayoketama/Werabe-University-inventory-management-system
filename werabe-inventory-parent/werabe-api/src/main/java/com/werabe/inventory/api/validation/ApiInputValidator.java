package com.werabe.inventory.api.validation;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * API-level shape validation only. Business rules remain in werabe-core.
 */
public final class ApiInputValidator {

    private ApiInputValidator() {
    }

    public static int requirePositiveId(int value, String fieldName) {
        if (value <= 0) {
            throw new IllegalArgumentException(fieldName + " must be greater than zero");
        }
        return value;
    }

    public static int requirePositiveQuantity(int value, String fieldName) {
        if (value <= 0) {
            throw new IllegalArgumentException(fieldName + " must be greater than zero");
        }
        return value;
    }

    public static String requireText(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " is required");
        }
        return value.trim();
    }

    public static LocalDate requireDate(LocalDate value, String fieldName) {
        if (value == null) {
            throw new IllegalArgumentException(fieldName + " is required");
        }
        return value;
    }

    public static void requireDateOrder(LocalDate start, LocalDate end,
                                        String startName, String endName) {
        if (end != null && end.isBefore(start)) {
            throw new IllegalArgumentException(endName + " cannot be earlier than " + startName);
        }
    }

    public static BigDecimal requireNonNegativeAmount(BigDecimal value, String fieldName) {
        if (value != null && value.signum() < 0) {
            throw new IllegalArgumentException(fieldName + " cannot be negative");
        }
        return value;
    }
}
