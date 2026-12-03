package com.werabe.inventory.desktop.model;

import com.fasterxml.jackson.annotation.JsonAlias;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

public class DashboardSummary {
    @JsonAlias({"totalUniqueItems", "itemCount"})
    private int totalItems;
    private int totalUnits;
    private int availableItems;
    private int issuedItems;
    private int lowStockItems;
    private int outOfStockItems;
    private int damagedItems;
    private int totalDepartments;
    private int totalSuppliers;
    private int pendingRequests;
    @JsonAlias({"inventoryValue"})
    private BigDecimal totalInventoryValue = BigDecimal.ZERO;

    private Map<String, Number> inventoryByDepartment = new LinkedHashMap<>();
    private Map<String, Number> itemsByCategory = new LinkedHashMap<>();
    private Map<String, Number> stockInMonthly = new LinkedHashMap<>();
    private Map<String, Number> stockOutMonthly = new LinkedHashMap<>();

    public int getTotalItems() { return totalItems; }
    public void setTotalItems(int totalItems) { this.totalItems = totalItems; }
    public int getTotalUnits() { return totalUnits; }
    public void setTotalUnits(int totalUnits) { this.totalUnits = totalUnits; }
    public int getAvailableItems() { return availableItems; }
    public void setAvailableItems(int availableItems) { this.availableItems = availableItems; }
    public int getIssuedItems() { return issuedItems; }
    public void setIssuedItems(int issuedItems) { this.issuedItems = issuedItems; }
    public int getLowStockItems() { return lowStockItems; }
    public void setLowStockItems(int lowStockItems) { this.lowStockItems = lowStockItems; }
    public int getOutOfStockItems() { return outOfStockItems; }
    public void setOutOfStockItems(int outOfStockItems) { this.outOfStockItems = outOfStockItems; }
    public int getDamagedItems() { return damagedItems; }
    public void setDamagedItems(int damagedItems) { this.damagedItems = damagedItems; }
    public int getTotalDepartments() { return totalDepartments; }
    public void setTotalDepartments(int totalDepartments) { this.totalDepartments = totalDepartments; }
    public int getTotalSuppliers() { return totalSuppliers; }
    public void setTotalSuppliers(int totalSuppliers) { this.totalSuppliers = totalSuppliers; }
    public int getPendingRequests() { return pendingRequests; }
    public void setPendingRequests(int pendingRequests) { this.pendingRequests = pendingRequests; }
    public BigDecimal getTotalInventoryValue() { return totalInventoryValue == null ? BigDecimal.ZERO : totalInventoryValue; }
    public void setTotalInventoryValue(BigDecimal totalInventoryValue) { this.totalInventoryValue = totalInventoryValue; }
    public Map<String, Number> getInventoryByDepartment() { return inventoryByDepartment; }
    public void setInventoryByDepartment(Map<String, Number> inventoryByDepartment) { this.inventoryByDepartment = inventoryByDepartment != null ? inventoryByDepartment : new LinkedHashMap<>(); }
    public Map<String, Number> getItemsByCategory() { return itemsByCategory; }
    public void setItemsByCategory(Map<String, Number> itemsByCategory) { this.itemsByCategory = itemsByCategory != null ? itemsByCategory : new LinkedHashMap<>(); }
    public Map<String, Number> getStockInMonthly() { return stockInMonthly; }
    public void setStockInMonthly(Map<String, Number> stockInMonthly) { this.stockInMonthly = stockInMonthly != null ? stockInMonthly : new LinkedHashMap<>(); }
    public Map<String, Number> getStockOutMonthly() { return stockOutMonthly; }
    public void setStockOutMonthly(Map<String, Number> stockOutMonthly) { this.stockOutMonthly = stockOutMonthly != null ? stockOutMonthly : new LinkedHashMap<>(); }
}
