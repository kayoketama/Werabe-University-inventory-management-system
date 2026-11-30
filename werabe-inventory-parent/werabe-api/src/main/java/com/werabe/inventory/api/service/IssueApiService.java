package com.werabe.inventory.api.service;

import com.werabe.inventory.api.dto.common.OperationResponse;
import com.werabe.inventory.api.dto.issue.IssueRequest;
import com.werabe.inventory.api.dto.issue.IssueResponse;
import com.werabe.inventory.api.exception.BusinessConflictException;
import com.werabe.inventory.api.exception.ResourceNotFoundException;
import com.werabe.inventory.api.mapper.ApiDtoMapper;
import com.werabe.inventory.api.validation.ApiInputValidator;
import com.werabe.inventory.model.IssuedItem;
import com.werabe.inventory.service.IssueService;
import org.springframework.stereotype.Service;

import java.sql.SQLException;
import java.util.List;

/**
 * API facade over IssueService issue reads and issue creation.
 */
@Service
public class IssueApiService {

    private final IssueService issueService;
    private final ApiReferenceValidator references;

    public IssueApiService(IssueService issueService, ApiReferenceValidator references) {
        this.issueService = issueService;
        this.references = references;
    }

    public List<IssueResponse> getIssues() throws SQLException {
        return ApiDtoMapper.toIssueResponses(issueService.getIssuedItems());
    }

    public IssueResponse getIssue(int issueId) throws SQLException {
        ApiInputValidator.requirePositiveId(issueId, "issueId");
        return issueService.getIssuedItems().stream()
                .filter(issue -> issue.getIssueId() == issueId)
                .findFirst()
                .map(ApiDtoMapper::toIssueResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Issue not found"));
    }

    public OperationResponse createIssue(IssueRequest request) throws SQLException {
        if (request == null) {
            throw new IllegalArgumentException("Request body is required");
        }
        int itemId = ApiInputValidator.requirePositiveId(request.itemId(), "itemId");
        int employeeId = ApiInputValidator.requirePositiveId(request.employeeId(), "employeeId");
        int departmentId = ApiInputValidator.requirePositiveId(request.departmentId(), "departmentId");
        int quantity = ApiInputValidator.requirePositiveQuantity(request.quantity(), "quantity");
        ApiInputValidator.requireDate(request.issueDate(), "issueDate");
        ApiInputValidator.requireDateOrder(request.issueDate(), request.expectedReturnDate(),
                "issueDate", "expectedReturnDate");

        references.requireItem(itemId);
        references.requireEmployee(employeeId);
        references.requireDepartment(departmentId);

        IssuedItem issue = new IssuedItem();
        issue.setItemId(itemId);
        issue.setEmployeeId(employeeId);
        issue.setDepartmentId(departmentId);
        issue.setQuantity(quantity);
        issue.setIssueDate(request.issueDate());
        issue.setExpectedReturnDate(request.expectedReturnDate());
        issue.setNotes(request.notes());
        try {
            issueService.issueItem(issue);
        } catch (IllegalStateException exception) {
            throw new BusinessConflictException(exception.getMessage());
        }
        return new OperationResponse("ISSUE_CREATED", "Issue recorded");
    }
}
