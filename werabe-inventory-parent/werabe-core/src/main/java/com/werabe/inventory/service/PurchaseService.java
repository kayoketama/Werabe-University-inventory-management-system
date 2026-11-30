package com.werabe.inventory.service;

import com.werabe.inventory.dao.PurchaseDAO;
import com.werabe.inventory.model.Purchase;
import com.werabe.inventory.util.ValidationUtil;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

public class PurchaseService {

    private final PurchaseDAO purchaseDAO;
    private final AuditService auditService;
    private final ActorProvider actorProvider;

    public PurchaseService() {
        this(new PurchaseDAO(), new AuditService(), ActorProvider.NO_ACTOR);
    }

    public PurchaseService(PurchaseDAO purchaseDAO,
                           AuditService auditService,
                           ActorProvider actorProvider) {
        this.purchaseDAO = purchaseDAO;
        this.auditService = auditService;
        this.actorProvider = actorProvider;
    }

    public List<Purchase> getAllPurchases() throws SQLException {
        return purchaseDAO.findAll();
    }

    public void recordPurchase(Purchase purchase) throws SQLException {
        if (purchase.getSupplierId() <= 0 || purchase.getItemId() <= 0
                || ValidationUtil.isBlank(purchase.getInvoiceNumber())
                || purchase.getPurchaseDate() == null) {
            throw new IllegalArgumentException("Please complete all required fields.");
        }
        if (!ValidationUtil.isPositiveInt(purchase.getQuantity())) {
            throw new IllegalArgumentException("Purchase quantity must be greater than zero.");
        }
        if (!ValidationUtil.isNonNegativePrice(purchase.getUnitPrice())) {
            throw new IllegalArgumentException("Unit price cannot be negative.");
        }
        if (purchase.getPurchaseDate().isAfter(LocalDate.now().plusDays(1))) {
            throw new IllegalArgumentException("Purchase date cannot be in the future.");
        }

        int receiverId = requireCurrentUserId();
        purchase.setReceivedBy(receiverId);
        purchase.setTotalAmount(purchase.getUnitPrice().multiply(BigDecimal.valueOf(purchase.getQuantity())));

        int id = purchaseDAO.recordPurchaseAtomic(purchase);
        auditService.log("RECORD_PURCHASE", "Purchase", String.valueOf(id),
                "Recorded purchase " + purchase.getInvoiceNumber() + " (qty " + purchase.getQuantity() + ")");
    }

    private int requireCurrentUserId() {
        Integer userId = actorProvider.getCurrentUserId();
        if (userId == null) {
            throw new IllegalStateException("No authenticated user is available for this action.");
        }
        return userId;
    }
}
