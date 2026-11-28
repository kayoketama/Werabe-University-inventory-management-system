package com.werabe.inventory.controller;

import com.werabe.inventory.dao.SupplierDAO;
import com.werabe.inventory.model.Item;
import com.werabe.inventory.model.Purchase;
import com.werabe.inventory.model.Supplier;
import com.werabe.inventory.service.InventoryService;
import com.werabe.inventory.service.PurchaseService;
import com.werabe.inventory.util.AlertUtil;
import com.werabe.inventory.util.DateUtil;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public class PurchaseController {

    @FXML private TextField searchField, invoiceField, quantityField, unitPriceField, notesField;
    @FXML private ComboBox<Supplier> supplierCombo;
    @FXML private ComboBox<Item> itemCombo;
    @FXML private ComboBox<String> paymentStatusCombo;
    @FXML private DatePicker purchaseDatePicker;
    @FXML private Label calculatedTotalLabel;
    @FXML private TableView<Purchase> purchaseTable;
    @FXML private TableColumn<Purchase, String> colInvoice, colDate, colSupplier, colItem, colUnitPrice, colTotal, colPayment;
    @FXML private TableColumn<Purchase, Number> colQty;

    private final PurchaseService purchaseService = new PurchaseService();
    private final SupplierDAO supplierDAO = new SupplierDAO();
    private final InventoryService inventoryService = new InventoryService();
    private List<Purchase> all = List.of();

    @FXML
    public void initialize() {
        colInvoice.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getInvoiceNumber()));
        colDate.setCellValueFactory(d -> new SimpleStringProperty(DateUtil.formatDate(d.getValue().getPurchaseDate())));
        colSupplier.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getSupplierName()));
        colItem.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getItemName()));
        colQty.setCellValueFactory(d -> new SimpleIntegerProperty(d.getValue().getQuantity()));
        colUnitPrice.setCellValueFactory(d -> new SimpleStringProperty(String.format("%,.2f", d.getValue().getUnitPrice())));
        colTotal.setCellValueFactory(d -> new SimpleStringProperty(String.format("%,.2f", d.getValue().getTotalAmount())));
        colPayment.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getPaymentStatus()));

        paymentStatusCombo.setItems(FXCollections.observableArrayList("Paid", "Pending", "Partial"));
        paymentStatusCombo.getSelectionModel().selectFirst();
        purchaseDatePicker.setValue(LocalDate.now());

        quantityField.textProperty().addListener((o, a, b) -> updateCalculatedTotal());
        unitPriceField.textProperty().addListener((o, a, b) -> updateCalculatedTotal());
        searchField.textProperty().addListener((o, a, q) -> filter(q));
        load();
    }

    private void updateCalculatedTotal() {
        try {
            int qty = Integer.parseInt(quantityField.getText().trim());
            BigDecimal price = new BigDecimal(unitPriceField.getText().trim());
            BigDecimal total = price.multiply(BigDecimal.valueOf(Math.max(0, qty)));
            calculatedTotalLabel.setText(String.format("Total Amount: ETB %,.2f", total));
        } catch (Exception e) {
            calculatedTotalLabel.setText("Total Amount: ETB 0.00");
        }
    }

    private void load() {
        try {
            supplierCombo.setItems(FXCollections.observableArrayList(supplierDAO.findAll()));
            itemCombo.setItems(FXCollections.observableArrayList(inventoryService.getAllItems()));
            all = purchaseService.getAllPurchases();
            filter(searchField.getText());
        } catch (Exception ex) {
            AlertUtil.showError("Load Error", "Unable to load purchases.");
        }
    }

    private void filter(String q) {
        String s = q == null ? "" : q.trim().toLowerCase();
        purchaseTable.setItems(FXCollections.observableArrayList(
                all.stream().filter(p -> s.isEmpty()
                        || p.getInvoiceNumber().toLowerCase().contains(s)
                        || p.getSupplierName().toLowerCase().contains(s)
                        || (p.getItemName() != null && p.getItemName().toLowerCase().contains(s))).toList()
        ));
    }

    @FXML
    public void handleRecordPurchase() {
        try {
            Supplier sup = supplierCombo.getValue();
            Item item = itemCombo.getValue();
            if (sup == null || item == null) {
                AlertUtil.showWarning("Validation", "Please select both a supplier and an item.");
                return;
            }
            Purchase p = new Purchase();
            p.setSupplierId(sup.getSupplierId());
            p.setItemId(item.getItemId());
            p.setPurchaseDate(purchaseDatePicker.getValue());
            p.setInvoiceNumber(invoiceField.getText().trim());
            p.setQuantity(Integer.parseInt(quantityField.getText().trim()));
            p.setUnitPrice(new BigDecimal(unitPriceField.getText().trim()));
            p.setPaymentStatus(paymentStatusCombo.getValue());
            p.setNotes(notesField.getText());

            purchaseService.recordPurchase(p);
            AlertUtil.showSuccess("Purchase recorded and inventory stock updated successfully.");
            invoiceField.clear(); quantityField.clear(); unitPriceField.clear(); notesField.clear();
            load();
        } catch (NumberFormatException ex) {
            AlertUtil.showWarning("Validation", "Quantity and unit price must be valid numbers.");
        } catch (Exception ex) {
            AlertUtil.showError("Purchase Error", ex.getMessage());
        }
    }
}
