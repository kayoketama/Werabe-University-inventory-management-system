package com.werabe.inventory.api.dto.dashboard;

import java.math.BigDecimal;
import java.util.Map;

/**
 * Explicit projection of core DashboardMetrics. No internal model objects are
 * returned directly.
 */
public record DashboardResponse(
        int totalItems,
        int availableItems,
        int issuedItems,
        int lowStockItems,
        int damagedItems,
        int totalDepartments,
        int totalSuppliers,
        BigDecimal totalInventoryValue,
        Map<String, Integer> inventoryByDepartment,
        Map<String, Integer> itemsByCategory,
        Map<String, Integer> stockInMonthly,
        Map<String, Integer> stockOutMonthly
) {
}
