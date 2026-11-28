package com.werabe.inventory.util;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.regex.Pattern;

/**
 * Centralized input validation rules for Werabe University Inventory System.
 */
public final class ValidationUtil {

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final Pattern PHONE_PATTERN =
            Pattern.compile("^[+0-9\\s()-]{7,25}$");
    private static final Pattern CODE_PATTERN =
            Pattern.compile("^[A-Za-z0-9_-]{2,40}$");

    private ValidationUtil() {
    }

    public static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    public static boolean isValidEmail(String email) {
        return email != null && EMAIL_PATTERN.matcher(email.trim()).matches();
    }

    public static boolean isValidPhone(String phone) {
        return phone != null && PHONE_PATTERN.matcher(phone.trim()).matches();
    }

    public static boolean isValidCode(String code) {
        return code != null && CODE_PATTERN.matcher(code.trim()).matches();
    }

    public static boolean isNonNegativeInt(int value) {
        return value >= 0;
    }

    public static boolean isPositiveInt(int value) {
        return value > 0;
    }

    public static boolean isNonNegativePrice(BigDecimal price) {
        return price != null && price.compareTo(BigDecimal.ZERO) >= 0;
    }

    public static boolean isValidDateRange(LocalDate start, LocalDate end) {
        if (start == null || end == null) {
            return true;
        }
        return !end.isBefore(start);
    }

    public static Integer parseNonNegativeInt(String text) {
        try {
            int val = Integer.parseInt(text.trim());
            return val >= 0 ? val : null;
        } catch (Exception e) {
            return null;
        }
    }

    public static BigDecimal parseNonNegativeDecimal(String text) {
        try {
            BigDecimal val = new BigDecimal(text.trim());
            return val.compareTo(BigDecimal.ZERO) >= 0 ? val : null;
        } catch (Exception e) {
            return null;
        }
    }
}
