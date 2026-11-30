package com.werabe.inventory.api.dto.purchase;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Frontend-safe purchase projection.
 *
 * <p>Supplier contact details, receiver user ID, credentials, SQL details, and
 * internal connection state are intentionally omitted.</p>
 */
public record PurchaseResponse(
        int purchaseId,
        int supplierId,
        String supplierName,
        LocalDate purchaseDate,
        String invoiceNumber,
        BigDecimal totalAmount,
        String paymentStatus,
        String receivedByName,
        String notes,
        List<PurchaseItemResponse> items
) {
}
