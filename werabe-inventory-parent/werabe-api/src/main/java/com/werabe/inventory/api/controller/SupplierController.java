package com.werabe.inventory.api.controller;

import com.werabe.inventory.api.dto.supplier.SupplierResponse;
import com.werabe.inventory.api.service.SupplierApiService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.sql.SQLException;
import java.util.List;

@RestController
@RequestMapping("/api/suppliers")
public class SupplierController {

    private final SupplierApiService supplierApiService;

    public SupplierController(SupplierApiService supplierApiService) {
        this.supplierApiService = supplierApiService;
    }

    @GetMapping
    public List<SupplierResponse> getSuppliers() throws SQLException {
        return supplierApiService.getSuppliers();
    }

    @GetMapping("/{id}")
    public SupplierResponse getSupplier(@PathVariable int id) throws SQLException {
        return supplierApiService.getSupplier(id);
    }
}
