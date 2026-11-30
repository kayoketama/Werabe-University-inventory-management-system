package com.werabe.inventory.api.service;

import com.werabe.inventory.api.dto.supplier.SupplierResponse;
import com.werabe.inventory.api.exception.ResourceNotFoundException;
import com.werabe.inventory.api.mapper.ApiDtoMapper;
import com.werabe.inventory.dao.SupplierDAO;
import org.springframework.stereotype.Service;

import java.sql.SQLException;
import java.util.List;

/**
 * API facade over the framework-neutral supplier DAO. Single-supplier
 * lookups are resolved from findAll() because the core DAO has no findById().
 */
@Service
public class SupplierApiService {

    private final SupplierDAO supplierDAO;

    public SupplierApiService(SupplierDAO supplierDAO) {
        this.supplierDAO = supplierDAO;
    }

    public List<SupplierResponse> getSuppliers() throws SQLException {
        return ApiDtoMapper.toSupplierResponses(supplierDAO.findAll());
    }

    public SupplierResponse getSupplier(int supplierId) throws SQLException {
        return supplierDAO.findAll().stream()
                .filter(supplier -> supplier.getSupplierId() == supplierId)
                .findFirst()
                .map(ApiDtoMapper::toSupplierResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Supplier not found"));
    }
}
