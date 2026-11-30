package com.werabe.inventory.api.dto.returns;

import java.time.LocalDate;

/**
 * Explicit projection of a core ReturnedItem.
 */
public record ReturnResponse(
        int returnId,
        int issueId,
        int itemId,
        String itemName,
        int returnedBy,
        String returnedByName,
        LocalDate returnDate,
        String conditionBeforeReturn,
        String conditionAfterReturn,
        String remarks
) {
}
