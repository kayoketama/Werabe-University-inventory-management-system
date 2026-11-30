package com.werabe.inventory.api.controller;

import com.werabe.inventory.api.dto.common.OperationResponse;
import com.werabe.inventory.api.dto.stock.StockInRequest;
import com.werabe.inventory.api.dto.stock.StockOutRequest;
import com.werabe.inventory.api.dto.stock.StockTransactionResponse;
import com.werabe.inventory.api.service.StockApiService;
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
@RequestMapping("/api/stock")
public class StockController {

    private final StockApiService stockApiService;

    public StockController(StockApiService stockApiService) {
        this.stockApiService = stockApiService;
    }

    @GetMapping
    public List<StockTransactionResponse> getTransactions() throws SQLException {
        return stockApiService.getTransactions();
    }

    @GetMapping("/{id}")
    public StockTransactionResponse getTransaction(@PathVariable int id) throws SQLException {
        return stockApiService.getTransaction(id);
    }

    @PostMapping("/in")
    public ResponseEntity<OperationResponse> stockIn(@RequestBody StockInRequest request) throws SQLException {
        return ResponseEntity.status(HttpStatus.CREATED).body(stockApiService.stockIn(request));
    }

    @PostMapping("/out")
    public ResponseEntity<OperationResponse> stockOut(@RequestBody StockOutRequest request) throws SQLException {
        return ResponseEntity.status(HttpStatus.CREATED).body(stockApiService.stockOut(request));
    }
}
