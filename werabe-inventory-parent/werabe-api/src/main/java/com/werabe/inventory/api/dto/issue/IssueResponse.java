package com.werabe.inventory.api.dto.issue;

import java.time.LocalDate;

/**
 * Explicit projection of a core IssuedItem. No employee contact details are included.
 */
public record IssueResponse(
        int issueId,
        int itemId,
        String itemName,
        int employeeId,
        String employeeName,
        int departmentId,
        String departmentName,
        int quantity,
        LocalDate issueDate,
        LocalDate expectedReturnDate,
        int issuedBy,
        String issuedByName,
        String status,
        String notes
) {
}
