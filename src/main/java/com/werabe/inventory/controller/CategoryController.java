package com.werabe.inventory.controller;

import com.werabe.inventory.dao.CategoryDAO;
import com.werabe.inventory.model.Category;
import com.werabe.inventory.service.AuditService;
import com.werabe.inventory.util.AlertUtil;
import com.werabe.inventory.util.ValidationUtil;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;

import java.util.List;

public class CategoryController {

    @FXML private TextField searchField, nameField;
    @FXML private TextArea descriptionField;
    @FXML private TableView<Category> categoryTable;
    @FXML private TableColumn<Category, Number> colId, colCount;
    @FXML private TableColumn<Category, String> colName, colDesc;

    private final CategoryDAO categoryDAO = new CategoryDAO();
    private final AuditService auditService = new AuditService();
    private List<Category> allCategories = List.of();
    private Category selected;

    @FXML
    public void initialize() {
        colId.setCellValueFactory(d -> new SimpleIntegerProperty(d.getValue().getCategoryId()));
        colName.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getCategoryName()));
        colDesc.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getDescription()));
        colCount.setCellValueFactory(d -> new SimpleIntegerProperty(d.getValue().getItemCount()));

        categoryTable.getSelectionModel().selectedItemProperty().addListener((obs, o, c) -> {
            selected = c;
            if (c != null) {
                nameField.setText(c.getCategoryName());
                descriptionField.setText(c.getDescription());
            }
        });
        searchField.textProperty().addListener((obs, o, q) -> filter(q));
        load();
    }

    private void load() {
        try {
            allCategories = categoryDAO.findAll();
            filter(searchField.getText());
        } catch (Exception ex) {
            AlertUtil.showError("Load Error", "Unable to load categories.");
        }
    }

    private void filter(String query) {
        String q = query == null ? "" : query.trim().toLowerCase();
        categoryTable.setItems(FXCollections.observableArrayList(
                allCategories.stream().filter(c -> q.isEmpty() || c.getCategoryName().toLowerCase().contains(q)).toList()
        ));
    }

    @FXML
    public void handleSave() {
        if (ValidationUtil.isBlank(nameField.getText())) {
            AlertUtil.showWarning("Validation", "Please enter a category name.");
            return;
        }
        try {
            if (selected == null) {
                Category c = new Category();
                c.setCategoryName(nameField.getText().trim());
                c.setDescription(descriptionField.getText());
                categoryDAO.insert(c);
                auditService.log("ADD_CATEGORY", "Category", "", "Created category " + c.getCategoryName());
                AlertUtil.showSuccess("Category added successfully.");
            } else {
                selected.setCategoryName(nameField.getText().trim());
                selected.setDescription(descriptionField.getText());
                categoryDAO.update(selected);
                auditService.log("EDIT_CATEGORY", "Category", String.valueOf(selected.getCategoryId()), "Updated category " + selected.getCategoryName());
                AlertUtil.showSuccess("Category updated successfully.");
            }
            handleClear();
            load();
        } catch (Exception ex) {
            AlertUtil.showError("Save Error", "Category name must be unique.");
        }
    }

    @FXML
    public void handleDelete() {
        if (selected == null) {
            AlertUtil.showWarning("Selection", "Select a category to delete.");
            return;
        }
        if (!AlertUtil.showConfirmation("Delete Category", "Delete category " + selected.getCategoryName() + "?")) return;
        try {
            categoryDAO.delete(selected.getCategoryId());
            auditService.log("DELETE_CATEGORY", "Category", String.valueOf(selected.getCategoryId()), "Deleted category " + selected.getCategoryName());
            handleClear();
            load();
        } catch (Exception ex) {
            AlertUtil.showError("Delete Error", "Cannot delete a category that has assigned items.");
        }
    }

    @FXML
    public void handleClear() {
        selected = null;
        nameField.clear();
        descriptionField.clear();
        categoryTable.getSelectionModel().clearSelection();
    }
}
