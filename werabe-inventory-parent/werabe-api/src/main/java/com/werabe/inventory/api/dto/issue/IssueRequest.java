package com.werabe.inventory.api.dto.issue;

import java.time.LocalDate;

/**
 * API input for the existing IssueService.issueItem operation.
 * issuedBy is supplied by the ActorProvider through the core service.
 */
public record IssueRequest(
        int itemId,
        int employeeId,
        int departmentId,
        int quantity,
        LocalDate issueDate,
        LocalDate expectedReturnDate,
        String notes
) {
}
