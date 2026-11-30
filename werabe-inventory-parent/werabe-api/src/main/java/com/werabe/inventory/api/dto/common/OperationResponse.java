package com.werabe.inventory.api.dto.common;

/**
 * Structured result for write actions that do not expose a new resource ID.
 */
public record OperationResponse(
        String status,
        String message
) {
}
