package com.werabe.inventory.api.dto.damaged;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * API input for the existing IssueService.recordDamage operation.
 * recordedBy comes from the security context, never from this DTO.
 */
public record DamagedItemRequest(
        int itemId,
        int quantity,
        String damageType,
        String description,
        String reportedBy,
        LocalDate date,
        BigDecimal estimatedLoss,
        String actionTaken
) {
}
