package com.werabe.inventory.api.controller;

import com.werabe.inventory.api.dto.item.ItemResponse;
import com.werabe.inventory.api.service.ItemApiService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.sql.SQLException;
import java.util.List;

@RestController
@RequestMapping("/api/items")
public class ItemController {

    private final ItemApiService itemApiService;

    public ItemController(ItemApiService itemApiService) {
        this.itemApiService = itemApiService;
    }

    @GetMapping
    public List<ItemResponse> getItems() throws SQLException {
        return itemApiService.getItems();
    }

    @GetMapping("/{id}")
    public ItemResponse getItem(@PathVariable int id) throws SQLException {
        return itemApiService.getItem(id);
    }
}
