package com.werabe.inventory.model;

import java.time.LocalDate;

public class ReturnedItem {
    private int returnId;
    private int issueId;
    private int itemId;
    private String itemName;
    private int returnedBy;
    private String returnedByName;
    private LocalDate returnDate;
    private String conditionBeforeReturn;
    private String conditionAfterReturn;
    private String remarks;

    public int getReturnId() { return returnId; }
    public void setReturnId(int returnId) { this.returnId = returnId; }
    public int getIssueId() { return issueId; }
    public void setIssueId(int issueId) { this.issueId = issueId; }
    public int getItemId() { return itemId; }
    public void setItemId(int itemId) { this.itemId = itemId; }
    public String getItemName() { return itemName; }
    public void setItemName(String itemName) { this.itemName = itemName; }
    public int getReturnedBy() { return returnedBy; }
    public void setReturnedBy(int returnedBy) { this.returnedBy = returnedBy; }
    public String getReturnedByName() { return returnedByName; }
    public void setReturnedByName(String returnedByName) { this.returnedByName = returnedByName; }
    public LocalDate getReturnDate() { return returnDate; }
    public void setReturnDate(LocalDate returnDate) { this.returnDate = returnDate; }
    public String getConditionBeforeReturn() { return conditionBeforeReturn; }
    public void setConditionBeforeReturn(String conditionBeforeReturn) { this.conditionBeforeReturn = conditionBeforeReturn; }
    public String getConditionAfterReturn() { return conditionAfterReturn; }
    public void setConditionAfterReturn(String conditionAfterReturn) { this.conditionAfterReturn = conditionAfterReturn; }
    public String getRemarks() { return remarks; }
    public void setRemarks(String remarks) { this.remarks = remarks; }
}
