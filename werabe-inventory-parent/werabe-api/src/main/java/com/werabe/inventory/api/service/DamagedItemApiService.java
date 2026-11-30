package com.werabe.inventory.api.service;

import com.werabe.inventory.api.dto.common.OperationResponse;
import com.werabe.inventory.api.dto.damaged.DamagedItemRequest;
import com.werabe.inventory.api.dto.damaged.DamagedItemResponse;
import com.werabe.inventory.api.exception.BusinessConflictException;
import com.werabe.inventory.api.exception.ResourceNotFoundException;
import com.werabe.inventory.api.mapper.ApiDtoMapper;
import com.werabe.inventory.api.validation.ApiInputValidator;
import com.werabe.inventory.model.DamagedItem;
import com.werabe.inventory.service.IssueService;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;

/**
 * API facade over IssueService damaged-item operations, backed by DamagedItemDAO.
 */
@Service
public class DamagedItemApiService {

    private final IssueService issueService;
    private final ApiReferenceValidator references;

    public DamagedItemApiService(IssueService issueService, ApiReferenceValidator references) {
        this.issueService = issueService;
        this.references = references;
    }

    public List<DamagedItemResponse> getDamagedItems() throws SQLException {
        return ApiDtoMapper.toDamagedItemResponses(issueService.getDamagedItems());
    }

    public DamagedItemResponse getDamagedItem(int damageId) throws SQLException {
        ApiInputValidator.requirePositiveId(damageId, "damageId");
        return issueService.getDamagedItems().stream()
                .filter(damaged -> damaged.getDamageId() == damageId)
                .findFirst()
                .map(ApiDtoMapper::toDamagedItemResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Damaged item not found"));
    }

    public OperationResponse recordDamage(DamagedItemRequest request) throws SQLException {
        if (request == null) {
            throw new IllegalArgumentException("Request body is required");
        }
        int itemId = ApiInputValidator.requirePositiveId(request.itemId(), "itemId");
        int quantity = ApiInputValidator.requirePositiveQuantity(request.quantity(), "quantity");
        String damageType = ApiInputValidator.requireText(request.damageType(), "damageType");
        String description = ApiInputValidator.requireText(request.description(), "description");
        String reportedBy = ApiInputValidator.requireText(request.reportedBy(), "reportedBy");
        ApiInputValidator.requireDate(request.date(), "date");
        BigDecimal estimatedLoss = ApiInputValidator.requireNonNegativeAmount(
                request.estimatedLoss(), "estimatedLoss");

        references.requireItem(itemId);

        DamagedItem damaged = new DamagedItem();
        damaged.setItemId(itemId);
        damaged.setQuantity(quantity);
        damaged.setDamageType(damageType);
        damaged.setDescription(description);
        damaged.setReportedBy(reportedBy);
        damaged.setDate(request.date());
        damaged.setEstimatedLoss(estimatedLoss == null ? BigDecimal.ZERO : estimatedLoss);
        damaged.setActionTaken(trimToNull(request.actionTaken()));
        try {
            issueService.recordDamage(damaged);
        } catch (IllegalStateException exception) {
            throw new BusinessConflictException(exception.getMessage());
        }
        return new OperationResponse("DAMAGE_REPORTED", "Damage reported");
    }

    private static String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
