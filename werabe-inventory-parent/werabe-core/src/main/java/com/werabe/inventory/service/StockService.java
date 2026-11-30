package com.werabe.inventory.service;

import com.werabe.inventory.dao.StockDAO;
import com.werabe.inventory.model.StockTransaction;
import com.werabe.inventory.util.ValidationUtil;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

public class StockService {

    private final StockDAO stockDAO;
    private final AuditService auditService;
    private final ActorProvider actorProvider;

    public StockService() {
        this(new StockDAO(), new AuditService(), ActorProvider.NO_ACTOR);
    }

    public StockService(StockDAO stockDAO,
                        AuditService auditService,
                        ActorProvider actorProvider) {
        this.stockDAO = stockDAO;
        this.auditService = auditService;
        this.actorProvider = actorProvider;
    }

    public List<StockTransaction> getAllTransactions() throws SQLException {
        return stockDAO.findAllTransactions();
    }

    public void stockIn(int itemId, int quantity, Integer supplierId, String referenceNumber,
                        LocalDate date, String receivedBy, String notes) throws SQLException {
        if (itemId <= 0 || ValidationUtil.isBlank(referenceNumber) || ValidationUtil.isBlank(receivedBy) || date == null) {
            throw new IllegalArgumentException("Please complete all required fields.");
        }
        if (!ValidationUtil.isPositiveInt(quantity)) {
            throw new IllegalArgumentException("Quantity must be greater than zero.");
        }
        int userId = requireCurrentUserId();
        stockDAO.recordStockIn(itemId, quantity, supplierId, referenceNumber.trim(), date, receivedBy.trim(), userId, notes);
        auditService.log("STOCK_IN", "Item", String.valueOf(itemId),
                "Stock In +" + quantity + " (Ref: " + referenceNumber + ")");
    }

    public void stockOut(int itemId, int quantity, int departmentId, String requestedBy,
                         String approvedBy, LocalDate date, String purpose, String referenceNumber, String notes) throws SQLException {
        if (itemId <= 0 || departmentId <= 0 || ValidationUtil.isBlank(requestedBy)
                || ValidationUtil.isBlank(approvedBy) || ValidationUtil.isBlank(purpose) || date == null) {
            throw new IllegalArgumentException("Please complete all required fields.");
        }
        if (!ValidationUtil.isPositiveInt(quantity)) {
            throw new IllegalArgumentException("Quantity must be greater than zero.");
        }
        int userId = requireCurrentUserId();
        String ref = ValidationUtil.isBlank(referenceNumber) ? "OUT-" + System.currentTimeMillis() : referenceNumber.trim();
        stockDAO.recordStockOut(itemId, quantity, departmentId, requestedBy.trim(), approvedBy.trim(),
                date, purpose.trim(), userId, ref, notes);
        auditService.log("STOCK_OUT", "Item", String.valueOf(itemId),
                "Stock Out -" + quantity + " to dept ID " + departmentId + " (" + purpose + ")");
    }

    private int requireCurrentUserId() {
        Integer userId = actorProvider.getCurrentUserId();
        if (userId == null) {
            throw new IllegalStateException("No authenticated user is available for this action.");
        }
        return userId;
    }
}
