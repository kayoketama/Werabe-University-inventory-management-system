package com.werabe.inventory.api.service;

import com.werabe.inventory.api.dto.common.OperationResponse;
import com.werabe.inventory.api.dto.request.InventoryRequestCreateRequest;
import com.werabe.inventory.api.dto.request.InventoryRequestResponse;
import com.werabe.inventory.api.dto.request.RequestActionRequest;
import com.werabe.inventory.api.exception.ResourceNotFoundException;
import com.werabe.inventory.api.mapper.ApiDtoMapper;
import com.werabe.inventory.api.validation.ApiInputValidator;
import com.werabe.inventory.model.InventoryRequest;
import com.werabe.inventory.service.ActorProvider;
import com.werabe.inventory.service.RequestService;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import java.sql.SQLException;
import java.util.List;

/**
 * API facade over the existing RequestService workflow.
 */
@Service
public class RequestApiService {

    private final RequestService requestService;
    private final ApiReferenceValidator references;
    private final ActorProvider actorProvider;

    public RequestApiService(RequestService requestService,
                             ApiReferenceValidator references,
                             ActorProvider actorProvider) {
        this.requestService = requestService;
        this.references = references;
        this.actorProvider = actorProvider;
    }

    public List<InventoryRequestResponse> getRequests() throws SQLException {
        return ApiDtoMapper.toInventoryRequestResponses(requestService.getAllRequests());
    }

    public InventoryRequestResponse getRequest(int requestId) throws SQLException {
        ApiInputValidator.requirePositiveId(requestId, "requestId");
        return requestService.getAllRequests().stream()
                .filter(request -> request.getRequestId() == requestId)
                .findFirst()
                .map(ApiDtoMapper::toInventoryRequestResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Request not found"));
    }

    public OperationResponse submitRequest(InventoryRequestCreateRequest request) throws SQLException {
        if (request == null) {
            throw new IllegalArgumentException("Request body is required");
        }
        int departmentId = ApiInputValidator.requirePositiveId(request.departmentId(), "departmentId");
        int itemId = ApiInputValidator.requirePositiveId(request.itemId(), "itemId");
        int quantity = ApiInputValidator.requirePositiveQuantity(request.quantity(), "quantity");
        ApiInputValidator.requireText(request.purpose(), "purpose");

        references.requireDepartment(departmentId);
        references.requireItem(itemId);

        InventoryRequest inventoryRequest = new InventoryRequest();
        inventoryRequest.setDepartmentId(departmentId);
        inventoryRequest.setItemId(itemId);
        inventoryRequest.setQuantity(quantity);
        inventoryRequest.setPurpose(request.purpose().trim());
        inventoryRequest.setRequestDate(request.requestDate());
        inventoryRequest.setRemarks(request.remarks());
        requestService.submitRequest(inventoryRequest);
        return new OperationResponse("REQUEST_SUBMITTED", "Inventory request submitted");
    }

    public OperationResponse approveRequest(int requestId, RequestActionRequest request) throws SQLException {
        requireDecisionPermission("REQUEST_APPROVE");
        ApiInputValidator.requirePositiveId(requestId, "requestId");
        references.requireRequest(requestId);
        requestService.approveRequest(requestId, remarksOf(request));
        return new OperationResponse("REQUEST_APPROVED", "Inventory request approved");
    }

    public OperationResponse rejectRequest(int requestId, RequestActionRequest request) throws SQLException {
        requireDecisionPermission("REQUEST_APPROVE");
        ApiInputValidator.requirePositiveId(requestId, "requestId");
        references.requireRequest(requestId);
        requestService.rejectRequest(requestId, remarksOf(request));
        return new OperationResponse("REQUEST_REJECTED", "Inventory request rejected");
    }

    public OperationResponse completeRequest(int requestId, RequestActionRequest request) throws SQLException {
        requireDecisionPermission("STOCK_MANAGE");
        ApiInputValidator.requirePositiveId(requestId, "requestId");
        references.requireRequest(requestId);
        requestService.completeRequest(requestId);
        return new OperationResponse("REQUEST_COMPLETED", "Inventory request completed");
    }

    private void requireDecisionPermission(String permissionCode) {
        if (!actorProvider.hasPermission(permissionCode)) {
            throw new AccessDeniedException("Access denied");
        }
    }

    private static String remarksOf(RequestActionRequest request) {
        if (request == null || request.remarks() == null || request.remarks().isBlank()) {
            return null;
        }
        return request.remarks().trim();
    }
}
