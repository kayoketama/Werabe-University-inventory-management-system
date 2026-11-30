package com.werabe.inventory.api.dto.stock;

import java.time.LocalDate;

/**
 * API input for the existing StockService.stockIn operation.
 * The acting user is taken from the security context, never from this DTO.
 */
public record StockInRequest(
        int itemId,
        int quantity,
        Integer supplierId,
        String referenceNumber,
        LocalDate date,
        String receivedBy,
        String notes
) {
}
