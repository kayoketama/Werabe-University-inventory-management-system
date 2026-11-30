package com.werabe.inventory.api.controller;

import com.werabe.inventory.api.dto.common.OperationResponse;
import com.werabe.inventory.api.dto.returns.ReturnRequest;
import com.werabe.inventory.api.dto.returns.ReturnResponse;
import com.werabe.inventory.api.service.ReturnApiService;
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
@RequestMapping("/api/returns")
public class ReturnController {

    private final ReturnApiService returnApiService;

    public ReturnController(ReturnApiService returnApiService) {
        this.returnApiService = returnApiService;
    }

    @GetMapping
    public List<ReturnResponse> getReturns() throws SQLException {
        return returnApiService.getReturns();
    }

    @GetMapping("/{id}")
    public ReturnResponse getReturn(@PathVariable int id) throws SQLException {
        return returnApiService.getReturn(id);
    }

    @PostMapping
    public ResponseEntity<OperationResponse> recordReturn(@RequestBody ReturnRequest request) throws SQLException {
        return ResponseEntity.status(HttpStatus.CREATED).body(returnApiService.recordReturn(request));
    }
}
