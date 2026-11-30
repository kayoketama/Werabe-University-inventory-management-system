package com.werabe.inventory.api.dto.damaged;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Explicit projection of a core DamagedItem.
 */
public record DamagedItemResponse(
        int damageId,
        int itemId,
        String itemName,
        int quantity,
        String damageType,
        String description,
        String reportedBy,
        LocalDate date,
        BigDecimal estimatedLoss,
        String actionTaken
) {
}
