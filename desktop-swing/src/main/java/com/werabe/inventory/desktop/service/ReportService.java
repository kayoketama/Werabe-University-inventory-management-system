package com.werabe.inventory.desktop.service;

import com.werabe.inventory.desktop.api.ApiException;
import com.werabe.inventory.desktop.model.AuditLogDto;
import com.werabe.inventory.desktop.model.DamagedItemDto;
import com.werabe.inventory.desktop.model.DepartmentDto;
import com.werabe.inventory.desktop.model.InventoryRequestDto;
import com.werabe.inventory.desktop.model.IssuedItemDto;
import com.werabe.inventory.desktop.model.ItemDto;
import com.werabe.inventory.desktop.model.ReturnedItemDto;
import com.werabe.inventory.desktop.model.StockTransactionDto;
import com.werabe.inventory.desktop.model.SupplierDto;

import java.util.ArrayList;
import java.util.List;

/**
 * Generates live institutional reports from the Spring Boot REST API resources.
 */
public class ReportService {

    public enum ReportType {
        COMPLETE_INVENTORY("Complete Inventory Report"),
        LOW_STOCK("Low Stock Report"),
        OUT_OF_STOCK("Out of Stock Report"),
        STOCK_IN("Stock In Report"),
        STOCK_OUT("Stock Out Report"),
        ISSUED_ITEMS("Issued Items Report"),
        RETURNED_ITEMS("Returned Items Report"),
        DAMAGED_ITEMS("Damaged Items Report"),
        REQUESTS("Inventory Requests Report"),
        DEPARTMENTS("Departments Summary Report"),
        SUPPLIERS("Suppliers Directory Report"),
        AUDIT_LOGS("Security & Audit Log Report");

        private final String displayName;

        ReportType(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }

        @Override
        public String toString() {
            return displayName;
        }
    }

    public static class ReportTableData {
        private final String[] columns;
        private final List<String[]> rows;

        public ReportTableData(String[] columns, List<String[]> rows) {
            this.columns = columns;
            this.rows = rows;
        }

        public String[] getColumns() { return columns; }
        public List<String[]> getRows() { return rows; }
    }

    private final InventoryService inventoryService;
    private final StockService stockService;
    private final AssetLifecycleService assetService;
    private final RequestService requestService;
    private final DepartmentService departmentService;
    private final SupplierService supplierService;
    private final AuditService auditService;

    public ReportService(
            InventoryService inventoryService,
            StockService stockService,
            AssetLifecycleService assetService,
            RequestService requestService,
            DepartmentService departmentService,
            SupplierService supplierService,
            AuditService auditService
    ) {
        this.inventoryService = inventoryService;
        this.stockService = stockService;
        this.assetService = assetService;
        this.requestService = requestService;
        this.departmentService = departmentService;
        this.supplierService = supplierService;
        this.auditService = auditService;
    }

    public ReportTableData loadReport(ReportType type) throws ApiException {
        return switch (type) {
            case COMPLETE_INVENTORY -> buildInventoryReport(inventoryService.getAllItems());
            case LOW_STOCK -> buildInventoryReport(
                    inventoryService.getAllItems().stream()
                            .filter(i -> i.getQuantity() > 0 && i.getQuantity() <= i.getMinStockLevel())
                            .toList()
            );
            case OUT_OF_STOCK -> buildInventoryReport(
                    inventoryService.getAllItems().stream()
                            .filter(i -> i.getQuantity() <= 0)
                            .toList()
            );
            case STOCK_IN -> buildStockReport(
                    stockService.getTransactions().stream()
                            .filter(t -> "STOCK_IN".equalsIgnoreCase(t.getType()))
                            .toList()
            );
            case STOCK_OUT -> buildStockReport(
                    stockService.getTransactions().stream()
                            .filter(t -> "STOCK_OUT".equalsIgnoreCase(t.getType()))
                            .toList()
            );
            case ISSUED_ITEMS -> buildIssuedReport(assetService.getIssuedItems());
            case RETURNED_ITEMS -> buildReturnedReport(assetService.getReturnedItems());
            case DAMAGED_ITEMS -> buildDamagedReport(assetService.getDamagedItems());
            case REQUESTS -> buildRequestsReport(requestService.getAll());
            case DEPARTMENTS -> buildDepartmentsReport(departmentService.getAll());
            case SUPPLIERS -> buildSuppliersReport(supplierService.getAll());
            case AUDIT_LOGS -> buildAuditReport(auditService.getAuditLogs());
        };
    }

    private ReportTableData buildInventoryReport(List<ItemDto> items) {
        String[] cols = {"Code", "Item Name", "Category", "Department", "Qty", "Unit", "Unit Price (ETB)", "Total Value (ETB)", "Status"};
        List<String[]> rows = new ArrayList<>();
        for (ItemDto i : items) {
            rows.add(new String[]{
                    s(i.getItemCode()), s(i.getItemName()), s(i.getCategoryName()), s(i.getDepartmentName()),
                    String.valueOf(i.getQuantity()), s(i.getUnit()),
                    String.format("%.2f", i.getUnitPrice()),
                    String.format("%.2f", i.getComputedTotalValue()),
                    s(i.getEffectiveStatus())
            });
        }
        return new ReportTableData(cols, rows);
    }

    private ReportTableData buildStockReport(List<StockTransactionDto> txs) {
        String[] cols = {"Date", "Type", "Item", "Qty", "Reference", "Performed By", "Notes"};
        List<String[]> rows = new ArrayList<>();
        for (StockTransactionDto t : txs) {
            rows.add(new String[]{
                    s(t.getDate()), s(t.getType()), s(t.getItemName()),
                    String.valueOf(t.getQuantity()), s(t.getReferenceNumber()),
                    s(t.getPerformedBy()), s(t.getNotes())
            });
        }
        return new ReportTableData(cols, rows);
    }

    private ReportTableData buildIssuedReport(List<IssuedItemDto> list) {
        String[] cols = {"Issue #", "Asset Code", "Item", "Employee", "Department", "Qty", "Issue Date", "Expected Return", "Status"};
        List<String[]> rows = new ArrayList<>();
        for (IssuedItemDto x : list) {
            rows.add(new String[]{
                    String.valueOf(x.getId()), s(x.getAssetCode()), s(x.getItemName()),
                    s(x.getEmployeeName()), s(x.getDepartmentName()), String.valueOf(x.getQuantity()),
                    s(x.getIssueDate()), s(x.getExpectedReturnDate()), s(x.getStatus())
            });
        }
        return new ReportTableData(cols, rows);
    }

    private ReportTableData buildReturnedReport(List<ReturnedItemDto> list) {
        String[] cols = {"Return #", "Issue #", "Item", "Returned By", "Return Date", "Condition Before", "Condition After", "Remarks"};
        List<String[]> rows = new ArrayList<>();
        for (ReturnedItemDto r : list) {
            rows.add(new String[]{
                    String.valueOf(r.getId()), String.valueOf(r.getIssueId()), s(r.getItemName()),
                    s(r.getReturnedBy()), s(r.getReturnDate()), s(r.getConditionBefore()),
                    s(r.getConditionAfter()), s(r.getRemarks())
            });
        }
        return new ReportTableData(cols, rows);
    }

    private ReportTableData buildDamagedReport(List<DamagedItemDto> list) {
        String[] cols = {"Damage #", "Item", "Qty", "Damage Type", "Action Taken", "Est. Loss (ETB)", "Reported By", "Date"};
        List<String[]> rows = new ArrayList<>();
        for (DamagedItemDto d : list) {
            rows.add(new String[]{
                    String.valueOf(d.getId()), s(d.getItemName()), String.valueOf(d.getQuantity()),
                    s(d.getDamageType()), s(d.getActionTaken()),
                    String.format("%.2f", d.getEstimatedLoss()), s(d.getReportedBy()), s(d.getDate())
            });
        }
        return new ReportTableData(cols, rows);
    }

    private ReportTableData buildRequestsReport(List<InventoryRequestDto> list) {
        String[] cols = {"Request #", "Requester", "Department", "Item", "Qty", "Priority", "Status", "Request Date"};
        List<String[]> rows = new ArrayList<>();
        for (InventoryRequestDto r : list) {
            rows.add(new String[]{
                    String.valueOf(r.getId()), s(r.getRequesterName()), s(r.getDepartmentName()),
                    s(r.getItemName()), String.valueOf(r.getQuantity()), s(r.getPriority()),
                    s(r.getApprovalStatus()), s(r.getRequestDate())
            });
        }
        return new ReportTableData(cols, rows);
    }

    private ReportTableData buildDepartmentsReport(List<DepartmentDto> list) {
        String[] cols = {"Code", "Department Name", "Faculty / College", "Department Head", "Contact", "Location"};
        List<String[]> rows = new ArrayList<>();
        for (DepartmentDto d : list) {
            rows.add(new String[]{
                    s(d.getCode()), s(d.getName()), s(d.getFaculty()), s(d.getHead()), s(d.getContact()), s(d.getLocation())
            });
        }
        return new ReportTableData(cols, rows);
    }

    private ReportTableData buildSuppliersReport(List<SupplierDto> list) {
        String[] cols = {"Company Name", "Contact Person", "Phone", "Email", "TIN", "Status"};
        List<String[]> rows = new ArrayList<>();
        for (SupplierDto sup : list) {
            rows.add(new String[]{
                    s(sup.getCompanyName()), s(sup.getContactPerson()), s(sup.getPhone()),
                    s(sup.getEmail()), s(sup.getTin()), s(sup.getStatus())
            });
        }
        return new ReportTableData(cols, rows);
    }

    private ReportTableData buildAuditReport(List<AuditLogDto> list) {
        String[] cols = {"Date", "Time", "Username", "Action", "Record", "Description"};
        List<String[]> rows = new ArrayList<>();
        for (AuditLogDto a : list) {
            rows.add(new String[]{
                    s(a.getDate()), s(a.getTime()), s(a.getUsername()), s(a.getAction()),
                    s(a.getRecord()), s(a.getDescription())
            });
        }
        return new ReportTableData(cols, rows);
    }

    private static String s(String val) {
        return val == null || val.isBlank() ? "—" : val;
    }
}
