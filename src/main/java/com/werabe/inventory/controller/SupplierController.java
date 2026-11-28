package com.werabe.inventory.controller;

import com.werabe.inventory.dao.SupplierDAO;
import com.werabe.inventory.model.Supplier;
import com.werabe.inventory.util.AlertUtil;
import com.werabe.inventory.util.ValidationUtil;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

import java.util.List;

public class SupplierController {

    @FXML private TextField searchField, companyField, contactField, phoneField, emailField, addressField, tinField;
    @FXML private ComboBox<String> statusCombo;
    @FXML private TableView<Supplier> supplierTable;
    @FXML private TableColumn<Supplier, String> colCompany, colContact, colPhone, colEmail, colTin, colStatus;

    private final SupplierDAO supplierDAO = new SupplierDAO();
    private List<Supplier> all = List.of();
    private Supplier selected;

    @FXML
    public void initialize() {
        colCompany.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getCompanyName()));
        colContact.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getContactPerson()));
        colPhone.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getPhone()));
        colEmail.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getEmail()));
        colTin.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getTin()));
        colStatus.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getStatus()));

        statusCombo.setItems(FXCollections.observableArrayList("Active", "Inactive", "Blacklisted"));
        statusCombo.getSelectionModel().selectFirst();

        supplierTable.getSelectionModel().selectedItemProperty().addListener((obs, o, s) -> {
            selected = s;
            if (s != null) {
                companyField.setText(s.getCompanyName());
                contactField.setText(s.getContactPerson());
                phoneField.setText(s.getPhone());
                emailField.setText(s.getEmail());
                addressField.setText(s.getAddress());
                tinField.setText(s.getTin());
                statusCombo.setValue(s.getStatus());
            }
        });
        searchField.textProperty().addListener((obs, o, q) -> filter(q));
        load();
    }

    private void load() {
        try {
            all = supplierDAO.findAll();
            filter(searchField.getText());
        } catch (Exception ex) {
            AlertUtil.showError("Load Error", "Unable to load suppliers.");
        }
    }

    private void filter(String q) {
        String s = q == null ? "" : q.trim().toLowerCase();
        supplierTable.setItems(FXCollections.observableArrayList(
                all.stream().filter(sp -> s.isEmpty()
                        || sp.getCompanyName().toLowerCase().contains(s)
                        || sp.getTin().toLowerCase().contains(s)).toList()
        ));
    }

    @FXML
    public void handleSave() {
        if (ValidationUtil.isBlank(companyField.getText()) || ValidationUtil.isBlank(contactField.getText())
                || ValidationUtil.isBlank(tinField.getText()) || !ValidationUtil.isValidEmail(emailField.getText())) {
            AlertUtil.showWarning("Validation", "Please complete all required supplier fields with a valid email.");
            return;
        }
        try {
            Supplier s = selected != null ? selected : new Supplier();
            s.setCompanyName(companyField.getText().trim());
            s.setContactPerson(contactField.getText().trim());
            s.setPhone(phoneField.getText().trim());
            s.setEmail(emailField.getText().trim());
            s.setAddress(addressField.getText().trim());
            s.setTin(tinField.getText().trim());
            s.setStatus(statusCombo.getValue());
            if (selected == null) {
                supplierDAO.insert(s);
                AlertUtil.showSuccess("Supplier added successfully.");
            } else {
                supplierDAO.update(s);
                AlertUtil.showSuccess("Supplier updated successfully.");
            }
            handleClear();
            load();
        } catch (Exception ex) {
            AlertUtil.showError("Save Error", "Company name and TIN must be unique.");
        }
    }

    @FXML
    public void handleDelete() {
        if (selected == null) return;
        if (!AlertUtil.showConfirmation("Delete Supplier", "Delete supplier " + selected.getCompanyName() + "?")) return;
        try {
            supplierDAO.delete(selected.getSupplierId());
            handleClear();
            load();
        } catch (Exception ex) {
            AlertUtil.showError("Delete Error", "Cannot delete a supplier linked to existing purchases.");
        }
    }

    @FXML
    public void handleClear() {
        selected = null;
        companyField.clear(); contactField.clear(); phoneField.clear();
        emailField.clear(); addressField.clear(); tinField.clear();
        supplierTable.getSelectionModel().clearSelection();
    }
}
