package com.werabe.inventory.service;

import com.werabe.inventory.dao.DamagedItemDAO;
import com.werabe.inventory.dao.IssueDAO;
import com.werabe.inventory.dao.ReturnDAO;
import com.werabe.inventory.model.DamagedItem;
import com.werabe.inventory.model.IssuedItem;
import com.werabe.inventory.model.ReturnedItem;
import com.werabe.inventory.util.ValidationUtil;

import java.sql.SQLException;
import java.util.List;

public class IssueService {

    private final IssueDAO issueDAO;
    private final ReturnDAO returnDAO;
    private final DamagedItemDAO damagedItemDAO;
    private final AuditService auditService;
    private final ActorProvider actorProvider;

    public IssueService() {
        this(new IssueDAO(), new ReturnDAO(), new DamagedItemDAO(), new AuditService(), ActorProvider.NO_ACTOR);
    }

    public IssueService(IssueDAO issueDAO,
                        ReturnDAO returnDAO,
                        DamagedItemDAO damagedItemDAO,
                        AuditService auditService,
                        ActorProvider actorProvider) {
        this.issueDAO = issueDAO;
        this.returnDAO = returnDAO;
        this.damagedItemDAO = damagedItemDAO;
        this.auditService = auditService;
        this.actorProvider = actorProvider;
    }

    public List<IssuedItem> getIssuedItems() throws SQLException {
        issueDAO.markOverdueItems();
        return issueDAO.findAll();
    }

    public List<ReturnedItem> getReturnedItems() throws SQLException {
        return returnDAO.findAll();
    }

    public List<DamagedItem> getDamagedItems() throws SQLException {
        return damagedItemDAO.findAll();
    }

    public void issueItem(IssuedItem issue) throws SQLException {
        if (issue.getItemId() <= 0 || issue.getEmployeeId() <= 0 || issue.getDepartmentId() <= 0 || issue.getIssueDate() == null) {
            throw new IllegalArgumentException("Please complete all required fields.");
        }
        if (!ValidationUtil.isPositiveInt(issue.getQuantity())) {
            throw new IllegalArgumentException("Issued quantity must be greater than zero.");
        }
        if (!ValidationUtil.isValidDateRange(issue.getIssueDate(), issue.getExpectedReturnDate())) {
            throw new IllegalArgumentException("Expected return date cannot be earlier than issue date.");
        }

        int userId = requireCurrentUserId();
        issue.setIssuedBy(userId);
        int id = issueDAO.issueItemAtomic(issue);
        auditService.log("ISSUE_ITEM", "IssuedItem", String.valueOf(id),
                "Issued qty " + issue.getQuantity() + " of item ID " + issue.getItemId());
    }

    public void returnItem(ReturnedItem ret) throws SQLException {
        if (ret.getIssueId() <= 0 || ret.getReturnedBy() <= 0 || ret.getReturnDate() == null
                || ValidationUtil.isBlank(ret.getConditionAfterReturn())) {
            throw new IllegalArgumentException("Please complete all required fields.");
        }
        int userId = requireCurrentUserId();
        returnDAO.recordReturnAtomic(ret, userId);
        auditService.log("RETURN_ITEM", "IssuedItem", String.valueOf(ret.getIssueId()),
                "Returned issued asset #" + ret.getIssueId() + " in " + ret.getConditionAfterReturn() + " condition");
    }

    public void recordDamage(DamagedItem damaged) throws SQLException {
        if (damaged.getItemId() <= 0 || ValidationUtil.isBlank(damaged.getDamageType())
                || ValidationUtil.isBlank(damaged.getDescription()) || ValidationUtil.isBlank(damaged.getReportedBy())
                || damaged.getDate() == null) {
            throw new IllegalArgumentException("Please complete all required fields.");
        }
        if (!ValidationUtil.isPositiveInt(damaged.getQuantity())) {
            throw new IllegalArgumentException("Damaged quantity must be greater than zero.");
        }
        if (!ValidationUtil.isNonNegativePrice(damaged.getEstimatedLoss())) {
            throw new IllegalArgumentException("Estimated loss cannot be negative.");
        }
        int userId = requireCurrentUserId();
        damagedItemDAO.recordDamageAtomic(damaged, userId);
        auditService.log("DAMAGE_REPORT", "Item", String.valueOf(damaged.getItemId()),
                "Reported " + damaged.getQuantity() + " damaged unit(s): " + damaged.getDamageType());
    }

    private int requireCurrentUserId() {
        Integer userId = actorProvider.getCurrentUserId();
        if (userId == null) {
            throw new IllegalStateException("No authenticated user is available for this action.");
        }
        return userId;
    }
}
