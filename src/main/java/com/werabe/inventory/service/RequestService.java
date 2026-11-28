package com.werabe.inventory.service;

import com.werabe.inventory.config.SessionManager;
import com.werabe.inventory.dao.RequestDAO;
import com.werabe.inventory.model.InventoryRequest;
import com.werabe.inventory.util.ValidationUtil;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

public class RequestService {

    private final RequestDAO requestDAO = new RequestDAO();
    private final AuditService auditService = new AuditService();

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
        int requesterId = SessionManager.getCurrentUser() != null ? SessionManager.getCurrentUser().getUserId() : 1;
        req.setRequesterId(requesterId);
        if (req.getRequestDate() == null) req.setRequestDate(LocalDate.now());

        int id = requestDAO.createRequest(req);
        auditService.log("SUBMIT_REQUEST", "InventoryRequest", String.valueOf(id),
                "Submitted request for qty " + req.getQuantity() + " of item ID " + req.getItemId());
    }

    public void approveRequest(int requestId, String remarks) throws SQLException {
        if (!SessionManager.hasPermission("REQUEST_APPROVE")) {
            throw new SecurityException("You are not authorized to approve inventory requests.");
        }
        int approverId = SessionManager.getCurrentUser().getUserId();
        requestDAO.updateApprovalStatus(requestId, "Approved", approverId, remarks);
        auditService.log("APPROVE_REQUEST", "InventoryRequest", String.valueOf(requestId),
                "Approved inventory request #" + requestId);
    }

    public void rejectRequest(int requestId, String remarks) throws SQLException {
        if (!SessionManager.hasPermission("REQUEST_APPROVE")) {
            throw new SecurityException("You are not authorized to reject inventory requests.");
        }
        int approverId = SessionManager.getCurrentUser().getUserId();
        requestDAO.updateApprovalStatus(requestId, "Rejected", approverId, remarks);
        auditService.log("REJECT_REQUEST", "InventoryRequest", String.valueOf(requestId),
                "Rejected inventory request #" + requestId);
    }

    public void completeRequest(int requestId) throws SQLException {
        if (!SessionManager.hasPermission("STOCK_MANAGE")) {
            throw new SecurityException("Only inventory managers or administrators can complete requests.");
        }
        int approverId = SessionManager.getCurrentUser().getUserId();
        requestDAO.updateApprovalStatus(requestId, "Completed", approverId, "Fulfilled and dispatched");
        auditService.log("COMPLETE_REQUEST", "InventoryRequest", String.valueOf(requestId),
                "Completed inventory request #" + requestId);
    }
}
