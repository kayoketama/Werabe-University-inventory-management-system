package com.werabe.inventory.api.service;

import com.werabe.inventory.api.dto.item.ItemResponse;
import com.werabe.inventory.api.exception.ResourceNotFoundException;
import com.werabe.inventory.api.mapper.ApiDtoMapper;
import com.werabe.inventory.dao.ItemDAO;
import com.werabe.inventory.service.InventoryService;
import org.springframework.stereotype.Service;

import java.sql.SQLException;
import java.util.List;

/**
 * API facade over core inventory logic. Controllers never touch DAOs directly.
 */
@Service
public class ItemApiService {

    private final InventoryService inventoryService;
    private final ItemDAO itemDAO;

    public ItemApiService(InventoryService inventoryService,
                          ItemDAO itemDAO) {
        this.inventoryService = inventoryService;
        this.itemDAO = itemDAO;
    }

    public List<ItemResponse> getItems() throws SQLException {
        return ApiDtoMapper.toItemResponses(inventoryService.getAllItems());
    }

    public ItemResponse getItem(int itemId) throws SQLException {
        return itemDAO.findById(itemId)
                .map(ApiDtoMapper::toItemResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Item not found"));
    }
}
