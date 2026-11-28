package com.werabe.inventory.controller;

import com.werabe.inventory.model.DamagedItem;
import com.werabe.inventory.model.Item;
import com.werabe.inventory.service.InventoryService;
import com.werabe.inventory.service.IssueService;
import com.werabe.inventory.util.AlertUtil;
import com.werabe.inventory.util.DateUtil;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;

import java.math.BigDecimal;
import java.time.LocalDate;

public class DamagedController {

    @FXML private ComboBox<Item> itemCombo;
    @FXML private ComboBox<String> damageTypeCombo, actionCombo;
    @FXML private TextField quantityField, reportedByField, lossField;
    @FXML private DatePicker datePicker;
    @FXML private TextArea descriptionField;
    @FXML private TableView<DamagedItem> damagedTable;
    @FXML private TableColumn<DamagedItem, Number> colId, colQty;
    @FXML private TableColumn<DamagedItem, String> colItem, colType, colReportedBy, colDate, colLoss, colAction;

    private final IssueService issueService = new IssueService();
    private final InventoryService inventoryService = new InventoryService();

    @FXML
    public void initialize() {
        colId.setCellValueFactory(d -> new SimpleIntegerProperty(d.getValue().getDamageId()));
        colItem.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getItemName()));
        colQty.setCellValueFactory(d -> new SimpleIntegerProperty(d.getValue().getQuantity()));
        colType.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getDamageType()));
        colReportedBy.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getReportedBy()));
        colDate.setCellValueFactory(d -> new SimpleStringProperty(DateUtil.formatDate(d.getValue().getDate())));
        colLoss.setCellValueFactory(d -> new SimpleStringProperty(String.format("%,.2f", d.getValue().getEstimatedLoss())));
        colAction.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getActionTaken()));

        damageTypeCombo.setItems(FXCollections.observableArrayList("Physical", "Electrical", "Water", "Wear & Tear", "Accidental", "Obsolete"));
        actionCombo.setItems(FXCollections.observableArrayList("Under Repair", "Write-Off", "Replaced", "Pending Review"));
        damageTypeCombo.getSelectionModel().selectFirst();
        actionCombo.getSelectionModel().selectFirst();
        datePicker.setValue(LocalDate.now());
        load();
    }

    private void load() {
        try {
            itemCombo.setItems(FXCollections.observableArrayList(inventoryService.getAllItems()));
            damagedTable.setItems(FXCollections.observableArrayList(issueService.getDamagedItems()));
        } catch (Exception ex) {
            AlertUtil.showError("Load Error", "Unable to load damaged item records.");
        }
    }

    @FXML
    public void handleRecordDamage() {
        try {
            if (itemCombo.getValue() == null) {
                AlertUtil.showWarning("Validation", "Please select an inventory item.");
                return;
            }
            DamagedItem d = new DamagedItem();
            d.setItemId(itemCombo.getValue().getItemId());
            d.setQuantity(Integer.parseInt(quantityField.getText().trim()));
            d.setDamageType(damageTypeCombo.getValue());
            d.setReportedBy(reportedByField.getText().trim());
            d.setDate(datePicker.getValue());
            d.setEstimatedLoss(new BigDecimal(lossField.getText().trim()));
            d.setActionTaken(actionCombo.getValue());
            d.setDescription(descriptionField.getText().trim());

            issueService.recordDamage(d);
            AlertUtil.showSuccess("Damaged item recorded and inventory updated.");
            quantityField.clear(); reportedByField.clear(); lossField.clear(); descriptionField.clear();
            load();
        } catch (NumberFormatException ex) {
            AlertUtil.showWarning("Validation", "Quantity and estimated loss must be valid numbers.");
        } catch (Exception ex) {
            AlertUtil.showError("Damage Report Error", ex.getMessage());
        }
    }
}
