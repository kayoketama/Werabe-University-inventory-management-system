package com.werabe.inventory.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class Item {
    private int itemId;
    private String itemCode;
    private String itemName;
    private int categoryId;
    private String categoryName;
    private String description;
    private int quantity;
    private String unit;
    private BigDecimal unitPrice = BigDecimal.ZERO;
    private BigDecimal totalValue = BigDecimal.ZERO;
    private int minStockLevel;
    private int maxStockLevel;
    private String location;
    private int departmentId;
    private String departmentName;
    private Integer supplierId;
    private String supplierName;
    private String condition;
    private String status;
    private LocalDate dateAdded;
    private LocalDateTime lastUpdated;

    public void recalculateStatusAndTotal() {
        BigDecimal price = unitPrice != null ? unitPrice : BigDecimal.ZERO;
        this.totalValue = price.multiply(BigDecimal.valueOf(Math.max(0, quantity)));
        if ("Damaged".equalsIgnoreCase(condition)) {
            this.status = "Damaged";
        } else if (quantity <= 0) {
            this.status = "Out of Stock";
        } else if (quantity <= minStockLevel) {
            this.status = "Low Stock";
        } else if (!"Issued".equalsIgnoreCase(status)) {
            this.status = "Available";
        }
    }

    public int getItemId() { return itemId; }
    public void setItemId(int itemId) { this.itemId = itemId; }
    public String getItemCode() { return itemCode; }
    public void setItemCode(String itemCode) { this.itemCode = itemCode; }
    public String getItemName() { return itemName; }
    public void setItemName(String itemName) { this.itemName = itemName; }
    public int getCategoryId() { return categoryId; }
    public void setCategoryId(int categoryId) { this.categoryId = categoryId; }
    public String getCategoryName() { return categoryName; }
    public void setCategoryName(String categoryName) { this.categoryName = categoryName; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }
    public String getUnit() { return unit; }
    public void setUnit(String unit) { this.unit = unit; }
    public BigDecimal getUnitPrice() { return unitPrice; }
    public void setUnitPrice(BigDecimal unitPrice) { this.unitPrice = unitPrice; }
    public BigDecimal getTotalValue() { return totalValue; }
    public void setTotalValue(BigDecimal totalValue) { this.totalValue = totalValue; }
    public int getMinStockLevel() { return minStockLevel; }
    public void setMinStockLevel(int minStockLevel) { this.minStockLevel = minStockLevel; }
    public int getMaxStockLevel() { return maxStockLevel; }
    public void setMaxStockLevel(int maxStockLevel) { this.maxStockLevel = maxStockLevel; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public int getDepartmentId() { return departmentId; }
    public void setDepartmentId(int departmentId) { this.departmentId = departmentId; }
    public String getDepartmentName() { return departmentName; }
    public void setDepartmentName(String departmentName) { this.departmentName = departmentName; }
    public Integer getSupplierId() { return supplierId; }
    public void setSupplierId(Integer supplierId) { this.supplierId = supplierId; }
    public String getSupplierName() { return supplierName; }
    public void setSupplierName(String supplierName) { this.supplierName = supplierName; }
    public String getCondition() { return condition; }
    public void setCondition(String condition) { this.condition = condition; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public LocalDate getDateAdded() { return dateAdded; }
    public void setDateAdded(LocalDate dateAdded) { this.dateAdded = dateAdded; }
    public LocalDateTime getLastUpdated() { return lastUpdated; }
    public void setLastUpdated(LocalDateTime lastUpdated) { this.lastUpdated = lastUpdated; }

    @Override
    public String toString() { return itemCode + " — " + itemName; }
}
