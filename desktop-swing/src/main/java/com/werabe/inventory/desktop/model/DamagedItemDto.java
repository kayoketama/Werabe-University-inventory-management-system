package com.werabe.inventory.desktop.model;

import com.fasterxml.jackson.annotation.JsonAlias;

import java.math.BigDecimal;

public class DamagedItemDto {
    @JsonAlias({"damageId"})
    private Long id;
    private String assetCode;
    private Long itemId;
    private String itemName;
    private int quantity;
    private String damageType;
    private String description;
    private String reportedBy;
    private String date;
    private BigDecimal estimatedLoss = BigDecimal.ZERO;
    private String actionTaken;
    private String status;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getAssetCode() { return assetCode; }
    public void setAssetCode(String assetCode) { this.assetCode = assetCode; }
    public Long getItemId() { return itemId; }
    public void setItemId(Long itemId) { this.itemId = itemId; }
    public String getItemName() { return itemName; }
    public void setItemName(String itemName) { this.itemName = itemName; }
    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }
    public String getDamageType() { return damageType; }
    public void setDamageType(String damageType) { this.damageType = damageType; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getReportedBy() { return reportedBy; }
    public void setReportedBy(String reportedBy) { this.reportedBy = reportedBy; }
    public String getDate() { return date; }
    public void setDate(String date) { this.date = date; }
    public BigDecimal getEstimatedLoss() { return estimatedLoss == null ? BigDecimal.ZERO : estimatedLoss; }
    public void setEstimatedLoss(BigDecimal estimatedLoss) { this.estimatedLoss = estimatedLoss; }
    public String getActionTaken() { return actionTaken; }
    public void setActionTaken(String actionTaken) { this.actionTaken = actionTaken; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
