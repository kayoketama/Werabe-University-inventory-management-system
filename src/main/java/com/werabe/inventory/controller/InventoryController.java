package com.werabe.inventory.controller;

import com.werabe.inventory.dao.CategoryDAO;
import com.werabe.inventory.dao.DepartmentDAO;
import com.werabe.inventory.dao.SupplierDAO;
import com.werabe.inventory.model.Category;
import com.werabe.inventory.model.Department;
import com.werabe.inventory.model.Item;
import com.werabe.inventory.model.Supplier;
import com.werabe.inventory.service.InventoryService;
import com.werabe.inventory.util.AlertUtil;
import com.werabe.inventory.util.ExportUtil;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.Pagination;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.stage.FileChooser;

import java.io.File;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public class InventoryController {

    private static final int PAGE_SIZE = 15;

    @FXML private TextField searchField;
    @FXML private ComboBox<String> categoryFilter;
    @FXML private ComboBox<String> statusFilter;
    @FXML private TableView<Item> inventoryTable;
    @FXML private TableColumn<Item, String> colCode, colName, colCategory, colDepartment, colUnitPrice, colTotalValue, colCondition, colStatus;
    @FXML private TableColumn<Item, Number> colQty;
    @FXML private Pagination pagination;

    private final InventoryService inventoryService = new InventoryService();
    private final CategoryDAO categoryDAO = new CategoryDAO();
    private final DepartmentDAO departmentDAO = new DepartmentDAO();
    private final SupplierDAO supplierDAO = new SupplierDAO();

    private List<Item> allItems = List.of();
    private List<Item> filteredItems = List.of();

    @FXML
    public void initialize() {
        setupColumns();
        statusFilter.setItems(FXCollections.observableArrayList("All Statuses", "Available", "Low Stock", "Out of Stock", "Issued", "Damaged"));
        statusFilter.getSelectionModel().selectFirst();

        searchField.textProperty().addListener((o, a, b) -> applyFilters());
        categoryFilter.valueProperty().addListener((o, a, b) -> applyFilters());
        statusFilter.valueProperty().addListener((o, a, b) -> applyFilters());
        pagination.currentPageIndexProperty().addListener((o, a, idx) -> renderPage(idx.intValue()));

        loadData();
    }

    private void setupColumns() {
        colCode.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getItemCode()));
        colName.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getItemName()));
        colCategory.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getCategoryName()));
        colDepartment.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getDepartmentName()));
        colQty.setCellValueFactory(d -> new SimpleIntegerProperty(d.getValue().getQuantity()));
        colUnitPrice.setCellValueFactory(d -> new SimpleStringProperty(String.format("%,.2f", d.getValue().getUnitPrice())));
        colTotalValue.setCellValueFactory(d -> new SimpleStringProperty(String.format("%,.2f", d.getValue().getTotalValue())));
        colCondition.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getCondition()));
        colStatus.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getStatus()));
    }

    private void loadData() {
        try {
            allItems = inventoryService.getAllItems();
            List<String> cats = new java.util.ArrayList<>();
            cats.add("All Categories");
            categoryDAO.findAll().forEach(c -> cats.add(c.getCategoryName()));
            categoryFilter.setItems(FXCollections.observableArrayList(cats));
            categoryFilter.getSelectionModel().selectFirst();
            applyFilters();
        } catch (Exception ex) {
            AlertUtil.showError("Load Error", "Unable to load university inventory records.");
        }
    }

    private void applyFilters() {
        String q = searchField.getText() == null ? "" : searchField.getText().trim().toLowerCase();
        String cat = categoryFilter.getValue();
        String st = statusFilter.getValue();

        filteredItems = allItems.stream().filter(i -> {
            boolean matchesQuery = q.isEmpty()
                    || i.getItemCode().toLowerCase().contains(q)
                    || i.getItemName().toLowerCase().contains(q)
                    || (i.getLocation() != null && i.getLocation().toLowerCase().contains(q));
            boolean matchesCat = cat == null || "All Categories".equals(cat) || cat.equals(i.getCategoryName());
            boolean matchesStatus = st == null || "All Statuses".equals(st) || st.equals(i.getStatus());
            return matchesQuery && matchesCat && matchesStatus;
        }).toList();

        int pageCount = Math.max(1, (int) Math.ceil((double) filteredItems.size() / PAGE_SIZE));
        pagination.setPageCount(pageCount);
        pagination.setCurrentPageIndex(0);
        renderPage(0);
    }

    private void renderPage(int pageIdx) {
        int from = pageIdx * PAGE_SIZE;
        int to = Math.min(from + PAGE_SIZE, filteredItems.size());
        if (from >= filteredItems.size()) {
            inventoryTable.setItems(FXCollections.observableArrayList());
        } else {
            inventoryTable.setItems(FXCollections.observableArrayList(filteredItems.subList(from, to)));
        }
    }

    @FXML
    public void handleAddItem() {
        showItemDialog(null).ifPresent(item -> {
            try {
                inventoryService.addItem(item);
                AlertUtil.showSuccess("Item added successfully.");
                loadData();
            } catch (Exception ex) {
                AlertUtil.showError("Validation Error", ex.getMessage());
            }
        });
    }

    @FXML
    public void handleEditItem() {
        Item selected = inventoryTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            AlertUtil.showWarning("Selection Required", "Please select an inventory item to edit.");
            return;
        }
        showItemDialog(selected).ifPresent(updated -> {
            try {
                inventoryService.updateItem(updated);
                AlertUtil.showSuccess("Item updated successfully.");
                loadData();
            } catch (Exception ex) {
                AlertUtil.showError("Update Error", ex.getMessage());
            }
        });
    }

    @FXML
    public void handleDeleteItem() {
        Item selected = inventoryTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            AlertUtil.showWarning("Selection Required", "Please select an item to delete.");
            return;
        }
        if (!AlertUtil.showConfirmation("Confirm Deletion", "Delete item " + selected.getItemCode() + " (" + selected.getItemName() + ")?")) {
            return;
        }
        try {
            inventoryService.deleteItem(selected);
            AlertUtil.showSuccess("Item deleted successfully.");
            loadData();
        } catch (Exception ex) {
            AlertUtil.showError("Cannot Delete Item", "This item has linked transactions or issued asset history.");
        }
    }

    @FXML
    public void handleExportCsv() {
        FileChooser fc = new FileChooser();
        fc.setInitialFileName("werabe_inventory.csv");
        File f = fc.showSaveDialog(inventoryTable.getScene().getWindow());
        if (f == null) return;
        try {
            ExportUtil.exportToCsv(f,
                    List.of("Code", "Name", "Category", "Department", "Quantity", "Unit Price", "Total Value", "Status"),
                    filteredItems.stream().map(i -> List.of(
                            i.getItemCode(), i.getItemName(), i.getCategoryName(), i.getDepartmentName(),
                            String.valueOf(i.getQuantity()), i.getUnitPrice().toPlainString(),
                            i.getTotalValue().toPlainString(), i.getStatus()
                    )).toList());
            AlertUtil.showSuccess("Inventory exported to CSV successfully.");
        } catch (Exception ex) {
            AlertUtil.showError("Export Error", "Failed to export CSV file.");
        }
    }

    @FXML
    public void handleExportPdf() {
        FileChooser fc = new FileChooser();
        fc.setInitialFileName("werabe_inventory_report.pdf");
        File f = fc.showSaveDialog(inventoryTable.getScene().getWindow());
        if (f == null) return;
        try {
            BigDecimal sum = filteredItems.stream().map(Item::getTotalValue).reduce(BigDecimal.ZERO, BigDecimal::add);
            ExportUtil.exportToPdf(f, "Complete University Inventory Report",
                    List.of("Code", "Item Name", "Category", "Department", "Qty", "Unit Price", "Total Value", "Status"),
                    filteredItems.stream().map(i -> List.of(
                            i.getItemCode(), i.getItemName(), i.getCategoryName(), i.getDepartmentName(),
                            String.valueOf(i.getQuantity()), String.format("%,.2f", i.getUnitPrice()),
                            String.format("%,.2f", i.getTotalValue()), i.getStatus()
                    )).toList(),
                    String.format("Total Valuation: ETB %,.2f", sum));
            AlertUtil.showSuccess("PDF report generated successfully.");
        } catch (Exception ex) {
            AlertUtil.showError("PDF Error", "Failed to generate PDF report.");
        }
    }

    private Optional<Item> showItemDialog(Item existing) {
        try {
            Dialog<Item> dialog = new Dialog<>();
            dialog.setTitle(existing == null ? "Add Inventory Item" : "Edit Inventory Item");
            dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

            GridPane grid = new GridPane();
            grid.setHgap(10);
            grid.setVgap(10);
            grid.setPadding(new Insets(16));

            TextField code = new TextField(existing != null ? existing.getItemCode() : "");
            TextField name = new TextField(existing != null ? existing.getItemName() : "");
            ComboBox<Category> cat = new ComboBox<>(FXCollections.observableArrayList(categoryDAO.findAll()));
            ComboBox<Department> dept = new ComboBox<>(FXCollections.observableArrayList(departmentDAO.findAll()));
            ComboBox<Supplier> supp = new ComboBox<>(FXCollections.observableArrayList(supplierDAO.findAll()));
            TextField qty = new TextField(existing != null ? String.valueOf(existing.getQuantity()) : "0");
            TextField unit = new TextField(existing != null ? existing.getUnit() : "Unit");
            TextField price = new TextField(existing != null ? existing.getUnitPrice().toPlainString() : "0.00");
            TextField minStock = new TextField(existing != null ? String.valueOf(existing.getMinStockLevel()) : "5");
            TextField maxStock = new TextField(existing != null ? String.valueOf(existing.getMaxStockLevel()) : "100");
            TextField loc = new TextField(existing != null ? existing.getLocation() : "Central Store A");
            ComboBox<String> cond = new ComboBox<>(FXCollections.observableArrayList("New", "Good", "Fair", "Damaged", "Lost"));
            cond.setValue(existing != null ? existing.getCondition() : "New");

            if (existing != null) {
                cat.getItems().stream().filter(c -> c.getCategoryId() == existing.getCategoryId()).findFirst().ifPresent(cat::setValue);
                dept.getItems().stream().filter(d -> d.getDepartmentId() == existing.getDepartmentId()).findFirst().ifPresent(dept::setValue);
                if (existing.getSupplierId() != null) {
                    supp.getItems().stream().filter(s -> s.getSupplierId() == existing.getSupplierId()).findFirst().ifPresent(supp::setValue);
                }
            } else {
                cat.getSelectionModel().selectFirst();
                dept.getSelectionModel().selectFirst();
                supp.getSelectionModel().selectFirst();
            }

            grid.addRow(0, new Label("Item Code*:"), code, new Label("Item Name*:"), name);
            grid.addRow(1, new Label("Category*:"), cat, new Label("Department*:"), dept);
            grid.addRow(2, new Label("Supplier:"), supp, new Label("Condition:"), cond);
            grid.addRow(3, new Label("Quantity*:"), qty, new Label("Unit*:"), unit);
            grid.addRow(4, new Label("Unit Price*:"), price, new Label("Location*:"), loc);
            grid.addRow(5, new Label("Min Stock*:"), minStock, new Label("Max Stock*:"), maxStock);

            dialog.getDialogPane().setContent(grid);
            dialog.setResultConverter(btn -> {
                if (btn != ButtonType.OK) return null;
                Item item = existing != null ? existing : new Item();
                item.setItemCode(code.getText());
                item.setItemName(name.getText());
                item.setCategoryId(cat.getValue() != null ? cat.getValue().getCategoryId() : 0);
                item.setDepartmentId(dept.getValue() != null ? dept.getValue().getDepartmentId() : 0);
                item.setSupplierId(supp.getValue() != null ? supp.getValue().getSupplierId() : null);
                item.setQuantity(Integer.parseInt(qty.getText().trim()));
                item.setUnit(unit.getText());
                item.setUnitPrice(new BigDecimal(price.getText().trim()));
                item.setMinStockLevel(Integer.parseInt(minStock.getText().trim()));
                item.setMaxStockLevel(Integer.parseInt(maxStock.getText().trim()));
                item.setLocation(loc.getText());
                item.setCondition(cond.getValue());
                if (item.getDateAdded() == null) item.setDateAdded(LocalDate.now());
                return item;
            });
            return dialog.showAndWait();
        } catch (Exception ex) {
            AlertUtil.showError("Input Error", "Please check numeric fields and required selections.");
            return Optional.empty();
        }
    }
}
