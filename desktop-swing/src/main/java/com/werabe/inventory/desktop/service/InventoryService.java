package com.werabe.inventory.desktop.service;

import com.werabe.inventory.desktop.api.ApiClient;
import com.werabe.inventory.desktop.api.ApiException;
import com.werabe.inventory.desktop.model.ItemDto;

import java.util.List;

/**
 * Inventory item CRUD & low-stock queries backed by /api/items.
 */
public class InventoryService {

    private final ApiClient apiClient;

    public InventoryService(ApiClient apiClient) {
        this.apiClient = apiClient;
    }

    public List<ItemDto> getAllItems() throws ApiException {
        return apiClient.getList("/api/items", ItemDto.class);
    }

    public ItemDto getItemById(long id) throws ApiException {
        return apiClient.get("/api/items/" + id, ItemDto.class);
    }

    public List<ItemDto> getLowStockItems() throws ApiException {
        try {
            return apiClient.getList("/api/items/low-stock", ItemDto.class);
        } catch (ApiException ex) {
            if (ex.getStatusCode() == 404) {
                return getAllItems().stream()
                        .filter(item -> item.getQuantity() <= item.getMinStockLevel())
                        .toList();
            }
            throw ex;
        }
    }

    public ItemDto createItem(ItemDto item) throws ApiException {
        return apiClient.post("/api/items", item, ItemDto.class);
    }

    public ItemDto updateItem(long id, ItemDto item) throws ApiException {
        return apiClient.put("/api/items/" + id, item, ItemDto.class);
    }

    public void deleteItem(long id) throws ApiException {
        apiClient.delete("/api/items/" + id);
    }
}
