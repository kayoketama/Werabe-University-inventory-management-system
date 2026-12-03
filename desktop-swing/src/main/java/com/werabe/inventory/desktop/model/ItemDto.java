package com.werabe.inventory.desktop.model;

import com.fasterxml.jackson.annotation.JsonAlias;

import java.math.BigDecimal;

public class ItemDto {
    @JsonAlias({"itemId"})
    private Long id;
    @JsonAlias({"code"})
    private String itemCode;
    @JsonAlias({"name"})
    private String itemName;
    private String barcode;
    private Long categoryId;
    private String categoryName;
    private String description;
    private int quantity;
    private String unit;
    private BigDecimal unitPrice = BigDecimal.ZERO;
    private BigDecimal totalValue;
    private int minStockLevel;
    private int maxStockLevel;
    private Long locationId;
    private String location;
    private Long departmentId;
    private String departmentName;
    private Long supplierId;
    private String supplierName;
    private String condition;
    private String status;
    private String dateAdded;
    private String lastUpdated;

    public BigDecimal getComputedTotalValue() {
        if (totalValue != null) {
            return totalValue;
        }
        BigDecimal price = unitPrice == null ? BigDecimal.ZERO : unitPrice;
        return price.multiply(BigDecimal.valueOf(Math.max(0, quantity)));
    }

    public String getEffectiveStatus() {
        if (status != null && !status.isBlank()) {
            return status;
        }
        if ("Damaged".equalsIgnoreCase(condition)) return "Damaged";
        if (quantity <= 0) return "Out of Stock";
        if (quantity <= minStockLevel) return "Low Stock";
        return "Available";
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getItemCode() { return itemCode; }
    public void setItemCode(String itemCode) { this.itemCode = itemCode; }
    public String getItemName() { return itemName; }
    public void setItemName(String itemName) { this.itemName = itemName; }
    public String getBarcode() { return barcode; }
    public void setBarcode(String barcode) { this.barcode = barcode; }
    public Long getCategoryId() { return categoryId; }
    public void setCategoryId(Long categoryId) { this.categoryId = categoryId; }
    public String getCategoryName() { return categoryName; }
    public void setCategoryName(String categoryName) { this.categoryName = categoryName; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }
    public String getUnit() { return unit; }
    public void setUnit(String unit) { this.unit = unit; }
    public BigDecimal getUnitPrice() { return unitPrice == null ? BigDecimal.ZERO : unitPrice; }
    public void setUnitPrice(BigDecimal unitPrice) { this.unitPrice = unitPrice; }
    public BigDecimal getTotalValue() { return totalValue; }
    public void setTotalValue(BigDecimal totalValue) { this.totalValue = totalValue; }
    public int getMinStockLevel() { return minStockLevel; }
    public void setMinStockLevel(int minStockLevel) { this.minStockLevel = minStockLevel; }
    public int getMaxStockLevel() { return maxStockLevel; }
    public void setMaxStockLevel(int maxStockLevel) { this.maxStockLevel = maxStockLevel; }
    public Long getLocationId() { return locationId; }
    public void setLocationId(Long locationId) { this.locationId = locationId; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public Long getDepartmentId() { return departmentId; }
    public void setDepartmentId(Long departmentId) { this.departmentId = departmentId; }
    public String getDepartmentName() { return departmentName; }
    public void setDepartmentName(String departmentName) { this.departmentName = departmentName; }
    public Long getSupplierId() { return supplierId; }
    public void setSupplierId(Long supplierId) { this.supplierId = supplierId; }
    public String getSupplierName() { return supplierName; }
    public void setSupplierName(String supplierName) { this.supplierName = supplierName; }
    public String getCondition() { return condition; }
    public void setCondition(String condition) { this.condition = condition; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getDateAdded() { return dateAdded; }
    public void setDateAdded(String dateAdded) { this.dateAdded = dateAdded; }
    public String getLastUpdated() { return lastUpdated; }
    public void setLastUpdated(String lastUpdated) { this.lastUpdated = lastUpdated; }

    @Override
    public String toString() {
        return (itemCode != null ? itemCode + " — " : "") + (itemName != null ? itemName : "Item");
    }
}
