package com.werabe.inventory.api.dto.request;

import java.time.LocalDate;

/**
 * API input for the existing RequestService.submitRequest operation.
 * requesterId is supplied by the ActorProvider through the core service.
 */
public record InventoryRequestCreateRequest(
        int departmentId,
        int itemId,
        int quantity,
        String purpose,
        LocalDate requestDate,
        String remarks
) {
}
