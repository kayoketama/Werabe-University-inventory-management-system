package com.werabe.inventory.api.dto.stock;

import java.time.LocalDateTime;

/**
 * Explicit projection of a core StockTransaction.
 */
public record StockTransactionResponse(
        int transactionId,
        int itemId,
        String itemName,
        String itemCode,
        String transactionType,
        int quantity,
        String referenceNumber,
        LocalDateTime transactionDate,
        int performedBy,
        String performedByName,
        String departmentName,
        String supplierName,
        String purpose,
        String notes
) {
}
