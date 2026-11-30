package com.werabe.inventory.api.dto.request;

import java.time.LocalDate;

/**
 * Explicit projection of a core InventoryRequest.
 */
public record InventoryRequestResponse(
        int requestId,
        int requesterId,
        String requesterName,
        int departmentId,
        String departmentName,
        int itemId,
        String itemName,
        int quantity,
        String purpose,
        LocalDate requestDate,
        String approvalStatus,
        Integer approvedBy,
        String approvedByName,
        LocalDate approvalDate,
        String remarks
) {
}
