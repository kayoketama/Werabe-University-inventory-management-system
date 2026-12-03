package com.werabe.inventory.desktop.model;

import com.fasterxml.jackson.annotation.JsonAlias;

public class ReturnedItemDto {
    @JsonAlias({"returnId"})
    private Long id;
    private Long issueId;
    private Long itemId;
    private String itemName;
    private Long returnedByEmployeeId;
    @JsonAlias({"returnedByName"})
    private String returnedBy;
    private String returnDate;
    @JsonAlias({"conditionBeforeReturn"})
    private String conditionBefore;
    @JsonAlias({"conditionAfterReturn"})
    private String conditionAfter;
    private String remarks;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getIssueId() { return issueId; }
    public void setIssueId(Long issueId) { this.issueId = issueId; }
    public Long getItemId() { return itemId; }
    public void setItemId(Long itemId) { this.itemId = itemId; }
    public String getItemName() { return itemName; }
    public void setItemName(String itemName) { this.itemName = itemName; }
    public Long getReturnedByEmployeeId() { return returnedByEmployeeId; }
    public void setReturnedByEmployeeId(Long returnedByEmployeeId) { this.returnedByEmployeeId = returnedByEmployeeId; }
    public String getReturnedBy() { return returnedBy; }
    public void setReturnedBy(String returnedBy) { this.returnedBy = returnedBy; }
    public String getReturnDate() { return returnDate; }
    public void setReturnDate(String returnDate) { this.returnDate = returnDate; }
    public String getConditionBefore() { return conditionBefore; }
    public void setConditionBefore(String conditionBefore) { this.conditionBefore = conditionBefore; }
    public String getConditionAfter() { return conditionAfter; }
    public void setConditionAfter(String conditionAfter) { this.conditionAfter = conditionAfter; }
    public String getRemarks() { return remarks; }
    public void setRemarks(String remarks) { this.remarks = remarks; }
}
