package com.werabe.inventory.service;

import com.werabe.inventory.dao.ItemDAO;
import com.werabe.inventory.model.Item;
import com.werabe.inventory.util.ValidationUtil;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

public class InventoryService {

    private final ItemDAO itemDAO;
    private final AuditService auditService;

    public InventoryService() {
        this(new ItemDAO(), new AuditService());
    }

    public InventoryService(ItemDAO itemDAO, AuditService auditService) {
        this.itemDAO = itemDAO;
        this.auditService = auditService;
    }

    public List<Item> getAllItems() throws SQLException {
        return itemDAO.findAll();
    }

    public List<Item> getLowStockItems() throws SQLException {
        return itemDAO.findLowOrOutOfStock();
    }

    public void addItem(Item item) throws SQLException {
        validateItem(item, null);
        if (item.getDateAdded() == null) {
            item.setDateAdded(LocalDate.now());
        }
        item.recalculateStatusAndTotal();
        int id = itemDAO.insert(item);
        auditService.log("ADD_ITEM", "Item", String.valueOf(id),
                "Added item " + item.getItemCode() + " (" + item.getItemName() + "), qty " + item.getQuantity());
    }

    public void updateItem(Item item) throws SQLException {
        validateItem(item, item.getItemId());
        item.recalculateStatusAndTotal();
        itemDAO.update(item);
        auditService.log("EDIT_ITEM", "Item", String.valueOf(item.getItemId()),
                "Updated item " + item.getItemCode() + " (" + item.getItemName() + ")");
    }

    public void deleteItem(Item item) throws SQLException {
        itemDAO.delete(item.getItemId());
        auditService.log("DELETE_ITEM", "Item", String.valueOf(item.getItemId()),
                "Deleted item " + item.getItemCode() + " (" + item.getItemName() + ")");
    }

    private void validateItem(Item item, Integer excludeId) throws SQLException {
        if (ValidationUtil.isBlank(item.getItemCode()) || ValidationUtil.isBlank(item.getItemName())
                || ValidationUtil.isBlank(item.getUnit()) || ValidationUtil.isBlank(item.getLocation())) {
            throw new IllegalArgumentException("Please complete all required fields.");
        }
        if (!ValidationUtil.isValidCode(item.getItemCode())) {
            throw new IllegalArgumentException("Item code must contain only letters, numbers, hyphens, or underscores.");
        }
        if (!ValidationUtil.isNonNegativeInt(item.getQuantity()) || !ValidationUtil.isNonNegativeInt(item.getMinStockLevel())
                || !ValidationUtil.isNonNegativeInt(item.getMaxStockLevel())) {
            throw new IllegalArgumentException("Quantities and stock thresholds cannot be negative.");
        }
        if (!ValidationUtil.isNonNegativePrice(item.getUnitPrice())) {
            throw new IllegalArgumentException("Unit price cannot be negative.");
        }
        if (itemDAO.existsByCode(item.getItemCode().trim(), excludeId)) {
            throw new IllegalArgumentException("Duplicate item code: " + item.getItemCode() + " already exists.");
        }
        item.setItemCode(item.getItemCode().trim().toUpperCase());
        item.setItemName(item.getItemName().trim());
    }
}
