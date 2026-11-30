package com.werabe.inventory.api.controller;

import com.werabe.inventory.api.dto.common.OperationResponse;
import com.werabe.inventory.api.dto.damaged.DamagedItemRequest;
import com.werabe.inventory.api.dto.damaged.DamagedItemResponse;
import com.werabe.inventory.api.service.DamagedItemApiService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.sql.SQLException;
import java.util.List;

@RestController
@RequestMapping("/api/damaged-items")
public class DamagedItemController {

    private final DamagedItemApiService damagedItemApiService;

    public DamagedItemController(DamagedItemApiService damagedItemApiService) {
        this.damagedItemApiService = damagedItemApiService;
    }

    @GetMapping
    public List<DamagedItemResponse> getDamagedItems() throws SQLException {
        return damagedItemApiService.getDamagedItems();
    }

    @GetMapping("/{id}")
    public DamagedItemResponse getDamagedItem(@PathVariable int id) throws SQLException {
        return damagedItemApiService.getDamagedItem(id);
    }

    @PostMapping
    public ResponseEntity<OperationResponse> recordDamage(@RequestBody DamagedItemRequest request) throws SQLException {
        return ResponseEntity.status(HttpStatus.CREATED).body(damagedItemApiService.recordDamage(request));
    }
}
