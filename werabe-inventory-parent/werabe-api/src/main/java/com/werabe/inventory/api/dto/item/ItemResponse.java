package com.werabe.inventory.api.dto.item;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record ItemResponse(
        int itemId,
        String itemCode,
        String itemName,
        int categoryId,
        String categoryName,
        String description,
        int quantity,
        String unit,
        BigDecimal unitPrice,
        BigDecimal totalValue,
        int minStockLevel,
        int maxStockLevel,
        String location,
        int departmentId,
        String departmentName,
        Integer supplierId,
        String supplierName,
        String condition,
        String status,
        LocalDate dateAdded,
        LocalDateTime lastUpdated
) {
}
