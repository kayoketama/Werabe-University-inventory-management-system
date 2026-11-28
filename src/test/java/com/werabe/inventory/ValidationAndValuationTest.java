package com.werabe.inventory;

import com.werabe.inventory.model.Item;
import com.werabe.inventory.util.PasswordUtil;
import com.werabe.inventory.util.ValidationUtil;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ValidationAndValuationTest {

    @Test
    void testItemValuationAndStatusTransitions() {
        Item item = new Item();
        item.setQuantity(12);
        item.setMinStockLevel(5);
        item.setUnitPrice(new BigDecimal("1500.00"));
        item.setCondition("New");
        item.recalculateStatusAndTotal();

        assertEquals(new BigDecimal("18000.00"), item.getTotalValue());
        assertEquals("Available", item.getStatus());

        item.setQuantity(4);
        item.recalculateStatusAndTotal();
        assertEquals("Low Stock", item.getStatus());

        item.setQuantity(0);
        item.recalculateStatusAndTotal();
        assertEquals("Out of Stock", item.getStatus());
    }

    @Test
    void testValidationRules() {
        assertTrue(ValidationUtil.isValidEmail("kedir.jemal@wru.edu.et"));
        assertFalse(ValidationUtil.isValidEmail("invalid-email"));
        assertTrue(ValidationUtil.isValidCode("WRU-CMP-001"));
        assertFalse(ValidationUtil.isNonNegativeInt(-1));
        assertFalse(ValidationUtil.isNonNegativePrice(new BigDecimal("-5.00")));
    }

    @Test
    void testPasswordHashing() {
        String hash = PasswordUtil.hashPassword("TestPass@2026");
        assertTrue(PasswordUtil.verifyPassword("TestPass@2026", hash));
        assertFalse(PasswordUtil.verifyPassword("WrongPass", hash));
    }
}
