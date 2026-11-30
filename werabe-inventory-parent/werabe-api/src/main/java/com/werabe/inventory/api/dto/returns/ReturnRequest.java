package com.werabe.inventory.api.dto.returns;

import java.time.LocalDate;

/**
 * API input for the existing IssueService.returnItem operation.
 * returnedBy is the employee returning the asset; recordedBy comes from the actor.
 */
public record ReturnRequest(
        int issueId,
        int returnedBy,
        LocalDate returnDate,
        String conditionBeforeReturn,
        String conditionAfterReturn,
        String remarks
) {
}
