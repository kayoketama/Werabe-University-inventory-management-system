package com.werabe.inventory.api.dto.purchase;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * API input for the existing PurchaseService.recordPurchase operation.
 *
 * <p>The core service and DAO accept one item per purchase record, so this
 * request intentionally uses one item rather than an invented multi-item list.
 * The authenticated receiver is supplied by the ActorProvider in core and is
 * deliberately absent here.</p>
 */
public record PurchaseCreateRequest(
        int supplierId,
        LocalDate purchaseDate,
        String invoiceNumber,
        int itemId,
        int quantity,
        BigDecimal unitPrice,
        String paymentStatus,
        String notes
) {
}
