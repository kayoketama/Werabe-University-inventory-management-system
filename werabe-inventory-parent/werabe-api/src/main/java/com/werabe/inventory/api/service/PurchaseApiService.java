package com.werabe.inventory.api.service;

import com.werabe.inventory.api.dto.common.OperationResponse;
import com.werabe.inventory.api.dto.purchase.PurchaseCreateRequest;
import com.werabe.inventory.api.dto.purchase.PurchaseResponse;
import com.werabe.inventory.api.exception.ResourceNotFoundException;
import com.werabe.inventory.api.mapper.ApiDtoMapper;
import com.werabe.inventory.api.validation.ApiInputValidator;
import com.werabe.inventory.model.Purchase;
import com.werabe.inventory.service.PurchaseService;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

/**
 * API facade over the existing framework-neutral PurchaseService.
 */
@Service
public class PurchaseApiService {

    private final PurchaseService purchaseService;
    private final ApiReferenceValidator references;

    public PurchaseApiService(PurchaseService purchaseService, ApiReferenceValidator references) {
        this.purchaseService = purchaseService;
        this.references = references;
    }

    public List<PurchaseResponse> getPurchases() throws SQLException {
        return ApiDtoMapper.toPurchaseResponses(purchaseService.getAllPurchases());
    }

    public PurchaseResponse getPurchase(int purchaseId) throws SQLException {
        ApiInputValidator.requirePositiveId(purchaseId, "purchaseId");
        return getPurchases().stream()
                .filter(purchase -> purchase.purchaseId() == purchaseId)
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Purchase not found"));
    }

    public OperationResponse recordPurchase(PurchaseCreateRequest request) throws SQLException {
        requireBody(request);

        int supplierId = ApiInputValidator.requirePositiveId(request.supplierId(), "supplierId");
        LocalDate purchaseDate = ApiInputValidator.requireDate(request.purchaseDate(), "purchaseDate");
        String invoiceNumber = ApiInputValidator.requireText(request.invoiceNumber(), "invoiceNumber");
        int itemId = ApiInputValidator.requirePositiveId(request.itemId(), "itemId");
        int quantity = ApiInputValidator.requirePositiveQuantity(request.quantity(), "quantity");

        if (request.unitPrice() == null) {
            throw new IllegalArgumentException("unitPrice is required");
        }
        BigDecimal unitPrice = ApiInputValidator.requireNonNegativeAmount(request.unitPrice(), "unitPrice");
        String paymentStatus = requirePaymentStatus(request.paymentStatus());

        references.requireSupplier(supplierId);
        references.requireItem(itemId);

        Purchase purchase = new Purchase();
        purchase.setSupplierId(supplierId);
        purchase.setPurchaseDate(purchaseDate);
        purchase.setInvoiceNumber(invoiceNumber);
        purchase.setItemId(itemId);
        purchase.setQuantity(quantity);
        purchase.setUnitPrice(unitPrice);
        purchase.setPaymentStatus(paymentStatus);
        purchase.setNotes(trimToNull(request.notes()));

        purchaseService.recordPurchase(purchase);
        return new OperationResponse("PURCHASE_RECORDED", "Purchase recorded");
    }

    private static void requireBody(PurchaseCreateRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Request body is required");
        }
    }

    private static String requirePaymentStatus(String value) {
        String paymentStatus = ApiInputValidator.requireText(value, "paymentStatus");
        if (!"Paid".equals(paymentStatus)
                && !"Pending".equals(paymentStatus)
                && !"Partial".equals(paymentStatus)) {
            throw new IllegalArgumentException("paymentStatus must be Paid, Pending, or Partial");
        }
        return paymentStatus;
    }

    private static String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
