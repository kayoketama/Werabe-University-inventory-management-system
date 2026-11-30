package com.werabe.inventory.api.dto.supplier;

/**
 * Supplier projection. TIN, phone, email, and address are deliberately
 * excluded from the API response.
 */
public record SupplierResponse(
        int supplierId,
        String companyName,
        String contactPerson,
        String status
) {
}
