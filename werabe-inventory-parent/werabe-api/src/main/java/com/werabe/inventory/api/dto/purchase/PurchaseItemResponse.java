package com.werabe.inventory.api.dto.purchase;

import java.math.BigDecimal;

/**
 * Explicit purchase-line projection. No core model is serialized directly.
 */
public record PurchaseItemResponse(
        int itemId,
        String itemName,
        int quantity,
        BigDecimal unitPrice
) {
}
