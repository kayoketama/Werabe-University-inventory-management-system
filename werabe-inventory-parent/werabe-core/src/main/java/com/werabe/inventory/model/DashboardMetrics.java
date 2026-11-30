package com.werabe.inventory.model;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

public class DashboardMetrics {
    private int totalItems;
    private int availableItems;
    private int issuedItems;
    private int lowStockItems;
    private int damagedItems;
    private int totalDepartments;
    private int totalSuppliers;
    private BigDecimal totalInventoryValue = BigDecimal.ZERO;

    private final Map<String, Integer> inventoryByDepartment = new LinkedHashMap<>();
    private final Map<String, Integer> itemsByCategory = new LinkedHashMap<>();
    private final Map<String, Integer> stockInMonthly = new LinkedHashMap<>();
    private final Map<String, Integer> stockOutMonthly = new LinkedHashMap<>();

    public int getTotalItems() { return totalItems; }
    public void setTotalItems(int totalItems) { this.totalItems = totalItems; }
    public int getAvailableItems() { return availableItems; }
    public void setAvailableItems(int availableItems) { this.availableItems = availableItems; }
    public int getIssuedItems() { return issuedItems; }
    public void setIssuedItems(int issuedItems) { this.issuedItems = issuedItems; }
    public int getLowStockItems() { return lowStockItems; }
    public void setLowStockItems(int lowStockItems) { this.lowStockItems = lowStockItems; }
    public int getDamagedItems() { return damagedItems; }
    public void setDamagedItems(int damagedItems) { this.damagedItems = damagedItems; }
    public int getTotalDepartments() { return totalDepartments; }
    public void setTotalDepartments(int totalDepartments) { this.totalDepartments = totalDepartments; }
    public int getTotalSuppliers() { return totalSuppliers; }
    public void setTotalSuppliers(int totalSuppliers) { this.totalSuppliers = totalSuppliers; }
    public BigDecimal getTotalInventoryValue() { return totalInventoryValue; }
    public void setTotalInventoryValue(BigDecimal totalInventoryValue) { this.totalInventoryValue = totalInventoryValue; }
    public Map<String, Integer> getInventoryByDepartment() { return inventoryByDepartment; }
    public Map<String, Integer> getItemsByCategory() { return itemsByCategory; }
    public Map<String, Integer> getStockInMonthly() { return stockInMonthly; }
    public Map<String, Integer> getStockOutMonthly() { return stockOutMonthly; }
}
