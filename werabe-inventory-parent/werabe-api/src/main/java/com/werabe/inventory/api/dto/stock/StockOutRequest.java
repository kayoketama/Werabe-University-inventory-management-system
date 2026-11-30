package com.werabe.inventory.api.dto.stock;

import java.time.LocalDate;

/**
 * API input for the existing StockService.stockOut operation.
 * The acting user is taken from the security context, never from this DTO.
 */
public record StockOutRequest(
        int itemId,
        int quantity,
        int departmentId,
        String requestedBy,
        String approvedBy,
        LocalDate date,
        String purpose,
        String referenceNumber,
        String notes
) {
}
