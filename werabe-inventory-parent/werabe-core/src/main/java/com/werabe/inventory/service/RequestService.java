package com.werabe.inventory.service;

import com.werabe.inventory.dao.RequestDAO;
import com.werabe.inventory.model.InventoryRequest;
import com.werabe.inventory.util.ValidationUtil;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

public class RequestService {

    private final RequestDAO requestDAO;
    private final AuditService auditService;
    private final ActorProvider actorProvider;

    public RequestService() {
        this(new RequestDAO(), new AuditService(), ActorProvider.NO_ACTOR);
    }

    public RequestService(RequestDAO requestDAO,
                          AuditService auditService,
                          ActorProvider actorProvider) {
        this.requestDAO = requestDAO;
        this.auditService = auditService;
        this.actorProvider = actorProvider;
    }

    public List<InventoryRequest> getAllRequests() throws SQLException {
        return requestDAO.findAll();
    }

    public void submitRequest(InventoryRequest req) throws SQLException {
        if (req.getDepartmentId() <= 0 || req.getItemId() <= 0 || ValidationUtil.isBlank(req.getPurpose())) {
            throw new IllegalArgumentException("Please complete all required fields.");
        }
        if (!ValidationUtil.isPositiveInt(req.getQuantity())) {
            throw new IllegalArgumentException("Requested quantity must be greater than zero.");
        }
        int requesterId = requireCurrentUserId();
        req.setRequesterId(requesterId);
        if (req.getRequestDate() == null) req.setRequestDate(LocalDate.now());

        int id = requestDAO.createRequest(req);
        auditService.log("SUBMIT_REQUEST", "InventoryRequest", String.valueOf(id),
                "Submitted request for qty " + req.getQuantity() + " of item ID " + req.getItemId());
    }

    public void approveRequest(int requestId, String remarks) throws SQLException {
        if (!actorProvider.hasPermission("REQUEST_APPROVE")) {
            throw new SecurityException("You are not authorized to approve inventory requests.");
        }
        int approverId = requireCurrentUserId();
        requestDAO.updateApprovalStatus(requestId, "Approved", approverId, remarks);
        auditService.log("APPROVE_REQUEST", "InventoryRequest", String.valueOf(requestId),
                "Approved inventory request #" + requestId);
    }

    public void rejectRequest(int requestId, String remarks) throws SQLException {
        if (!actorProvider.hasPermission("REQUEST_APPROVE")) {
            throw new SecurityException("You are not authorized to reject inventory requests.");
        }
        int approverId = requireCurrentUserId();
        requestDAO.updateApprovalStatus(requestId, "Rejected", approverId, remarks);
        auditService.log("REJECT_REQUEST", "InventoryRequest", String.valueOf(requestId),
                "Rejected inventory request #" + requestId);
    }

    public void completeRequest(int requestId) throws SQLException {
        if (!actorProvider.hasPermission("STOCK_MANAGE")) {
            throw new SecurityException("Only inventory managers or administrators can complete requests.");
        }
        int approverId = requireCurrentUserId();
        requestDAO.updateApprovalStatus(requestId, "Completed", approverId, "Fulfilled and dispatched");
        auditService.log("COMPLETE_REQUEST", "InventoryRequest", String.valueOf(requestId),
                "Completed inventory request #" + requestId);
    }

    /**
     * Approval actions historically required a logged-in desktop user.
     * Keep that requirement explicit instead of inventing a fallback user.
     */
    private int requireCurrentUserId() {
        Integer userId = actorProvider.getCurrentUserId();
        if (userId == null) {
            throw new IllegalStateException("No authenticated user is available for this action.");
        }
        return userId;
    }
}
