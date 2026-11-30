package com.werabe.inventory.api.service;

import com.werabe.inventory.api.dto.common.OperationResponse;
import com.werabe.inventory.api.dto.returns.ReturnRequest;
import com.werabe.inventory.api.dto.returns.ReturnResponse;
import com.werabe.inventory.api.exception.BusinessConflictException;
import com.werabe.inventory.api.exception.ResourceNotFoundException;
import com.werabe.inventory.api.mapper.ApiDtoMapper;
import com.werabe.inventory.api.validation.ApiInputValidator;
import com.werabe.inventory.model.ReturnedItem;
import com.werabe.inventory.service.IssueService;
import org.springframework.stereotype.Service;

import java.sql.SQLException;
import java.util.List;

/**
 * API facade over IssueService return operations, backed by ReturnDAO.
 */
@Service
public class ReturnApiService {

    private final IssueService issueService;
    private final ApiReferenceValidator references;

    public ReturnApiService(IssueService issueService, ApiReferenceValidator references) {
        this.issueService = issueService;
        this.references = references;
    }

    public List<ReturnResponse> getReturns() throws SQLException {
        return ApiDtoMapper.toReturnResponses(issueService.getReturnedItems());
    }

    public ReturnResponse getReturn(int returnId) throws SQLException {
        ApiInputValidator.requirePositiveId(returnId, "returnId");
        return issueService.getReturnedItems().stream()
                .filter(returned -> returned.getReturnId() == returnId)
                .findFirst()
                .map(ApiDtoMapper::toReturnResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Return not found"));
    }

    public OperationResponse recordReturn(ReturnRequest request) throws SQLException {
        if (request == null) {
            throw new IllegalArgumentException("Request body is required");
        }
        int issueId = ApiInputValidator.requirePositiveId(request.issueId(), "issueId");
        int returnedBy = ApiInputValidator.requirePositiveId(request.returnedBy(), "returnedBy");
        ApiInputValidator.requireDate(request.returnDate(), "returnDate");
        String conditionAfter = ApiInputValidator.requireText(
                request.conditionAfterReturn(), "conditionAfterReturn");

        references.requireIssue(issueId);
        references.requireEmployee(returnedBy);

        ReturnedItem returned = new ReturnedItem();
        returned.setIssueId(issueId);
        returned.setReturnedBy(returnedBy);
        returned.setReturnDate(request.returnDate());
        returned.setConditionBeforeReturn(trimToNull(request.conditionBeforeReturn()));
        returned.setConditionAfterReturn(conditionAfter);
        returned.setRemarks(request.remarks());
        try {
            issueService.returnItem(returned);
        } catch (IllegalStateException exception) {
            throw new BusinessConflictException(exception.getMessage());
        }
        return new OperationResponse("RETURN_RECORDED", "Return recorded");
    }

    private static String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
