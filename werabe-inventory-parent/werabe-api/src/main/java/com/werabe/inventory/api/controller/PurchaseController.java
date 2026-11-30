package com.werabe.inventory.api.controller;

import com.werabe.inventory.api.dto.common.OperationResponse;
import com.werabe.inventory.api.dto.purchase.PurchaseCreateRequest;
import com.werabe.inventory.api.dto.purchase.PurchaseResponse;
import com.werabe.inventory.api.service.PurchaseApiService;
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
@RequestMapping("/api/purchases")
public class PurchaseController {

    private final PurchaseApiService purchaseApiService;

    public PurchaseController(PurchaseApiService purchaseApiService) {
        this.purchaseApiService = purchaseApiService;
    }

    @GetMapping
    public List<PurchaseResponse> getPurchases() throws SQLException {
        return purchaseApiService.getPurchases();
    }

    @GetMapping("/{id}")
    public PurchaseResponse getPurchase(@PathVariable int id) throws SQLException {
        return purchaseApiService.getPurchase(id);
    }

    @PostMapping
    public ResponseEntity<OperationResponse> recordPurchase(
            @RequestBody PurchaseCreateRequest request) throws SQLException {
        return ResponseEntity.status(HttpStatus.CREATED).body(purchaseApiService.recordPurchase(request));
    }
}
