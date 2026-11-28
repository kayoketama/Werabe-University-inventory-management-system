package com.werabe.inventory.model;

import java.math.BigDecimal;
import java.time.LocalDate;

public class DamagedItem {
    private int damageId;
    private int itemId;
    private String itemName;
    private int quantity;
    private String damageType;
    private String description;
    private String reportedBy;
    private LocalDate date;
    private BigDecimal estimatedLoss = BigDecimal.ZERO;
    private String actionTaken;

    public int getDamageId() { return damageId; }
    public void setDamageId(int damageId) { this.damageId = damageId; }
    public int getItemId() { return itemId; }
    public void setItemId(int itemId) { this.itemId = itemId; }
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
    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }
    public BigDecimal getEstimatedLoss() { return estimatedLoss; }
    public void setEstimatedLoss(BigDecimal estimatedLoss) { this.estimatedLoss = estimatedLoss; }
    public String getActionTaken() { return actionTaken; }
    public void setActionTaken(String actionTaken) { this.actionTaken = actionTaken; }
}
