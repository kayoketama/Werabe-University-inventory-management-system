package com.werabe.inventory.api.service;

import com.werabe.inventory.api.dto.common.OperationResponse;
import com.werabe.inventory.api.dto.stock.StockInRequest;
import com.werabe.inventory.api.dto.stock.StockOutRequest;
import com.werabe.inventory.api.dto.stock.StockTransactionResponse;
import com.werabe.inventory.api.exception.BusinessConflictException;
import com.werabe.inventory.api.exception.ResourceNotFoundException;
import com.werabe.inventory.api.mapper.ApiDtoMapper;
import com.werabe.inventory.api.validation.ApiInputValidator;
import com.werabe.inventory.service.StockService;
import org.springframework.stereotype.Service;

import java.sql.SQLException;
import java.util.List;

/**
 * API facade over the existing framework-neutral StockService.
 */
@Service
public class StockApiService {

    private final StockService stockService;
    private final ApiReferenceValidator references;

    public StockApiService(StockService stockService, ApiReferenceValidator references) {
        this.stockService = stockService;
        this.references = references;
    }

    public List<StockTransactionResponse> getTransactions() throws SQLException {
        return ApiDtoMapper.toStockTransactionResponses(stockService.getAllTransactions());
    }

    public StockTransactionResponse getTransaction(int transactionId) throws SQLException {
        ApiInputValidator.requirePositiveId(transactionId, "transactionId");
        return stockService.getAllTransactions().stream()
                .filter(transaction -> transaction.getTransactionId() == transactionId)
                .findFirst()
                .map(ApiDtoMapper::toStockTransactionResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Transaction not found"));
    }

    public OperationResponse stockIn(StockInRequest request) throws SQLException {
        requireBody(request);
        int itemId = ApiInputValidator.requirePositiveId(request.itemId(), "itemId");
        int quantity = ApiInputValidator.requirePositiveQuantity(request.quantity(), "quantity");
        String referenceNumber = ApiInputValidator.requireText(request.referenceNumber(), "referenceNumber");
        String receivedBy = ApiInputValidator.requireText(request.receivedBy(), "receivedBy");
        ApiInputValidator.requireDate(request.date(), "date");

        references.requireItem(itemId);
        references.requireSupplier(request.supplierId());

        try {
            stockService.stockIn(itemId, quantity, request.supplierId(), referenceNumber,
                    request.date(), receivedBy, request.notes());
        } catch (IllegalStateException exception) {
            throw new BusinessConflictException(exception.getMessage());
        }
        return new OperationResponse("STOCK_IN_RECORDED", "Stock in recorded");
    }

    public OperationResponse stockOut(StockOutRequest request) throws SQLException {
        requireBody(request);
        int itemId = ApiInputValidator.requirePositiveId(request.itemId(), "itemId");
        int quantity = ApiInputValidator.requirePositiveQuantity(request.quantity(), "quantity");
        int departmentId = ApiInputValidator.requirePositiveId(request.departmentId(), "departmentId");
        ApiInputValidator.requireText(request.requestedBy(), "requestedBy");
        ApiInputValidator.requireText(request.approvedBy(), "approvedBy");
        ApiInputValidator.requireText(request.purpose(), "purpose");
        ApiInputValidator.requireDate(request.date(), "date");

        references.requireItem(itemId);
        references.requireDepartment(departmentId);

        try {
            stockService.stockOut(itemId, quantity, departmentId, request.requestedBy().trim(),
                    request.approvedBy().trim(), request.date(), request.purpose().trim(),
                    trimToNull(request.referenceNumber()), request.notes());
        } catch (IllegalStateException exception) {
            throw new BusinessConflictException(exception.getMessage());
        }
        return new OperationResponse("STOCK_OUT_RECORDED", "Stock out recorded");
    }

    private static void requireBody(Object request) {
        if (request == null) {
            throw new IllegalArgumentException("Request body is required");
        }
    }

    private static String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
