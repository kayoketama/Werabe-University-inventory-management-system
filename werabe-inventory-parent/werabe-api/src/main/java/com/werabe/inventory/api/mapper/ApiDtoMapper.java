package com.werabe.inventory.api.mapper;

import com.werabe.inventory.api.dto.category.CategoryResponse;
import com.werabe.inventory.api.dto.dashboard.DashboardResponse;
import com.werabe.inventory.api.dto.damaged.DamagedItemResponse;
import com.werabe.inventory.api.dto.department.DepartmentResponse;
import com.werabe.inventory.api.dto.employee.EmployeeResponse;
import com.werabe.inventory.api.dto.issue.IssueResponse;
import com.werabe.inventory.api.dto.item.ItemResponse;
import com.werabe.inventory.api.dto.location.LocationResponse;
import com.werabe.inventory.api.dto.permission.PermissionResponse;
import com.werabe.inventory.api.dto.report.ReportResponse;
import com.werabe.inventory.api.dto.role.RoleResponse;
import com.werabe.inventory.api.dto.purchase.PurchaseItemResponse;
import com.werabe.inventory.api.dto.purchase.PurchaseResponse;
import com.werabe.inventory.api.dto.request.InventoryRequestResponse;
import com.werabe.inventory.api.dto.returns.ReturnResponse;
import com.werabe.inventory.api.dto.stock.StockTransactionResponse;
import com.werabe.inventory.api.dto.supplier.SupplierResponse;
import com.werabe.inventory.api.dto.user.UserResponse;
import com.werabe.inventory.model.Category;
import com.werabe.inventory.model.DamagedItem;
import com.werabe.inventory.model.DashboardMetrics;
import com.werabe.inventory.model.Department;
import com.werabe.inventory.model.Employee;
import com.werabe.inventory.model.InventoryRequest;
import com.werabe.inventory.model.IssuedItem;
import com.werabe.inventory.model.Item;
import com.werabe.inventory.model.Location;
import com.werabe.inventory.model.Permission;
import com.werabe.inventory.model.Purchase;
import com.werabe.inventory.model.Role;
import com.werabe.inventory.model.ReturnedItem;
import com.werabe.inventory.model.StockTransaction;
import com.werabe.inventory.model.Supplier;
import com.werabe.inventory.model.User;
import com.werabe.inventory.service.ReportService;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Explicit model-to-DTO mapping. Core models are never returned directly.
 */
public final class ApiDtoMapper {

    private ApiDtoMapper() {
    }

    public static DashboardResponse toDashboardResponse(DashboardMetrics metrics) {
        return new DashboardResponse(
                metrics.getTotalItems(),
                metrics.getAvailableItems(),
                metrics.getIssuedItems(),
                metrics.getLowStockItems(),
                metrics.getDamagedItems(),
                metrics.getTotalDepartments(),
                metrics.getTotalSuppliers(),
                metrics.getTotalInventoryValue(),
                copyMap(metrics.getInventoryByDepartment()),
                copyMap(metrics.getItemsByCategory()),
                copyMap(metrics.getStockInMonthly()),
                copyMap(metrics.getStockOutMonthly())
        );
    }

    public static ReportResponse toReportResponse(String reportType,
                                                  ReportService.ReportData reportData) {
        List<List<String>> rows = reportData.rows().stream()
                .map(List::copyOf)
                .toList();
        return new ReportResponse(
                reportType,
                List.copyOf(reportData.headers()),
                rows,
                rows.size()
        );
    }

    public static ItemResponse toItemResponse(Item item) {
        return new ItemResponse(
                item.getItemId(),
                item.getItemCode(),
                item.getItemName(),
                item.getCategoryId(),
                item.getCategoryName(),
                item.getDescription(),
                item.getQuantity(),
                item.getUnit(),
                item.getUnitPrice(),
                item.getTotalValue(),
                item.getMinStockLevel(),
                item.getMaxStockLevel(),
                item.getLocation(),
                item.getDepartmentId(),
                item.getDepartmentName(),
                item.getSupplierId(),
                item.getSupplierName(),
                item.getCondition(),
                item.getStatus(),
                item.getDateAdded(),
                item.getLastUpdated()
        );
    }

    public static List<ItemResponse> toItemResponses(List<Item> items) {
        return items.stream().map(ApiDtoMapper::toItemResponse).toList();
    }

    public static CategoryResponse toCategoryResponse(Category category) {
        return new CategoryResponse(
                category.getCategoryId(),
                category.getCategoryName(),
                category.getDescription(),
                category.getItemCount()
        );
    }

    public static List<CategoryResponse> toCategoryResponses(List<Category> categories) {
        return categories.stream().map(ApiDtoMapper::toCategoryResponse).toList();
    }

    public static DepartmentResponse toDepartmentResponse(Department department) {
        return new DepartmentResponse(
                department.getDepartmentId(),
                department.getDepartmentName(),
                department.getDepartmentCode(),
                department.getFacultyCollege(),
                department.getHeadOfDepartment(),
                department.getLocation()
        );
    }

    public static List<DepartmentResponse> toDepartmentResponses(List<Department> departments) {
        return departments.stream().map(ApiDtoMapper::toDepartmentResponse).toList();
    }

    public static EmployeeResponse toEmployeeResponse(Employee employee) {
        return new EmployeeResponse(
                employee.getEmployeeId(),
                employee.getFullName(),
                employee.getPosition(),
                employee.getDepartmentId(),
                employee.getDepartmentName(),
                employee.getEmployeeType(),
                employee.getStatus()
        );
    }

    public static List<EmployeeResponse> toEmployeeResponses(List<Employee> employees) {
        return employees.stream().map(ApiDtoMapper::toEmployeeResponse).toList();
    }

    public static SupplierResponse toSupplierResponse(Supplier supplier) {
        return new SupplierResponse(
                supplier.getSupplierId(),
                supplier.getCompanyName(),
                supplier.getContactPerson(),
                supplier.getStatus()
        );
    }

    public static List<SupplierResponse> toSupplierResponses(List<Supplier> suppliers) {
        return suppliers.stream().map(ApiDtoMapper::toSupplierResponse).toList();
    }

    public static StockTransactionResponse toStockTransactionResponse(StockTransaction transaction) {
        return new StockTransactionResponse(
                transaction.getTransactionId(),
                transaction.getItemId(),
                transaction.getItemName(),
                transaction.getItemCode(),
                transaction.getTransactionType(),
                transaction.getQuantity(),
                transaction.getReferenceNumber(),
                transaction.getTransactionDate(),
                transaction.getPerformedBy(),
                transaction.getPerformedByName(),
                transaction.getDepartmentName(),
                transaction.getSupplierName(),
                transaction.getPurpose(),
                transaction.getNotes()
        );
    }

    public static List<StockTransactionResponse> toStockTransactionResponses(
            List<StockTransaction> transactions) {
        return transactions.stream().map(ApiDtoMapper::toStockTransactionResponse).toList();
    }

    public static IssueResponse toIssueResponse(IssuedItem issue) {
        return new IssueResponse(
                issue.getIssueId(),
                issue.getItemId(),
                issue.getItemName(),
                issue.getEmployeeId(),
                issue.getEmployeeName(),
                issue.getDepartmentId(),
                issue.getDepartmentName(),
                issue.getQuantity(),
                issue.getIssueDate(),
                issue.getExpectedReturnDate(),
                issue.getIssuedBy(),
                issue.getIssuedByName(),
                issue.getStatus(),
                issue.getNotes()
        );
    }

    public static List<IssueResponse> toIssueResponses(List<IssuedItem> issues) {
        return issues.stream().map(ApiDtoMapper::toIssueResponse).toList();
    }

    public static ReturnResponse toReturnResponse(ReturnedItem returned) {
        return new ReturnResponse(
                returned.getReturnId(),
                returned.getIssueId(),
                returned.getItemId(),
                returned.getItemName(),
                returned.getReturnedBy(),
                returned.getReturnedByName(),
                returned.getReturnDate(),
                returned.getConditionBeforeReturn(),
                returned.getConditionAfterReturn(),
                returned.getRemarks()
        );
    }

    public static List<ReturnResponse> toReturnResponses(List<ReturnedItem> returns) {
        return returns.stream().map(ApiDtoMapper::toReturnResponse).toList();
    }

    public static DamagedItemResponse toDamagedItemResponse(DamagedItem damaged) {
        return new DamagedItemResponse(
                damaged.getDamageId(),
                damaged.getItemId(),
                damaged.getItemName(),
                damaged.getQuantity(),
                damaged.getDamageType(),
                damaged.getDescription(),
                damaged.getReportedBy(),
                damaged.getDate(),
                damaged.getEstimatedLoss(),
                damaged.getActionTaken()
        );
    }

    public static List<DamagedItemResponse> toDamagedItemResponses(List<DamagedItem> damagedItems) {
        return damagedItems.stream().map(ApiDtoMapper::toDamagedItemResponse).toList();
    }

    public static InventoryRequestResponse toInventoryRequestResponse(InventoryRequest request) {
        return new InventoryRequestResponse(
                request.getRequestId(),
                request.getRequesterId(),
                request.getRequesterName(),
                request.getDepartmentId(),
                request.getDepartmentName(),
                request.getItemId(),
                request.getItemName(),
                request.getQuantity(),
                request.getPurpose(),
                request.getRequestDate(),
                request.getApprovalStatus(),
                request.getApprovedBy(),
                request.getApprovedByName(),
                request.getApprovalDate(),
                request.getRemarks()
        );
    }

    public static List<InventoryRequestResponse> toInventoryRequestResponses(
            List<InventoryRequest> requests) {
        return requests.stream().map(ApiDtoMapper::toInventoryRequestResponse).toList();
    }

    public static PurchaseItemResponse toPurchaseItemResponse(Purchase purchase) {
        return new PurchaseItemResponse(
                purchase.getItemId(),
                purchase.getItemName(),
                purchase.getQuantity(),
                purchase.getUnitPrice()
        );
    }

    public static PurchaseResponse toPurchaseResponse(List<Purchase> purchaseRows) {
        Purchase first = purchaseRows.get(0);
        List<PurchaseItemResponse> items = purchaseRows.stream()
                .filter(row -> row.getItemId() > 0)
                .map(ApiDtoMapper::toPurchaseItemResponse)
                .toList();
        BigDecimal totalAmount = first.getTotalAmount() != null ? first.getTotalAmount() : BigDecimal.ZERO;
        return new PurchaseResponse(
                first.getPurchaseId(),
                first.getSupplierId(),
                first.getSupplierName(),
                first.getPurchaseDate(),
                first.getInvoiceNumber(),
                totalAmount,
                first.getPaymentStatus(),
                first.getReceivedByName(),
                first.getNotes(),
                items
        );
    }

    public static List<PurchaseResponse> toPurchaseResponses(List<Purchase> purchases) {
        Map<Integer, List<Purchase>> grouped = new LinkedHashMap<>();
        for (Purchase purchase : purchases) {
            grouped.computeIfAbsent(purchase.getPurchaseId(), ignored -> new ArrayList<>()).add(purchase);
        }
        return grouped.values().stream()
                .map(ApiDtoMapper::toPurchaseResponse)
                .toList();
    }

    public static UserResponse toUserResponse(List<User> userRows) {
        User first = userRows.get(0);
        Set<String> roles = new LinkedHashSet<>();
        for (User row : userRows) {
            if (row.getRoleName() != null && !row.getRoleName().isBlank()) {
                roles.add(row.getRoleName().trim());
            }
        }
        return new UserResponse(
                first.getUserId(),
                first.getUsername(),
                first.getFullName(),
                first.getEmail(),
                first.getPhone(),
                first.getDepartmentId(),
                first.getDepartmentName(),
                first.getStatus(),
                Set.copyOf(roles)
        );
    }

    public static List<UserResponse> toUserResponses(List<User> users) {
        Map<Integer, List<User>> grouped = new LinkedHashMap<>();
        for (User user : users) {
            grouped.computeIfAbsent(user.getUserId(), ignored -> new ArrayList<>()).add(user);
        }
        return grouped.values().stream()
                .map(ApiDtoMapper::toUserResponse)
                .toList();
    }

    public static RoleResponse toRoleResponse(Role role) {
        return new RoleResponse(
                role.getRoleId(),
                role.getRoleName(),
                role.getDescription()
        );
    }

    public static List<RoleResponse> toRoleResponses(List<Role> roles) {
        return roles.stream().map(ApiDtoMapper::toRoleResponse).toList();
    }

    public static PermissionResponse toPermissionResponse(Permission permission) {
        return new PermissionResponse(
                permission.getPermissionId(),
                permission.getPermissionCode(),
                permission.getDescription()
        );
    }

    public static List<PermissionResponse> toPermissionResponses(List<Permission> permissions) {
        return permissions.stream().map(ApiDtoMapper::toPermissionResponse).toList();
    }

    public static LocationResponse toLocationResponse(Location location) {
        return new LocationResponse(
                location.getLocationId(),
                location.getBuildingName(),
                location.getRoomNumber(),
                location.getCampusZone(),
                location.getDescription()
        );
    }

    public static List<LocationResponse> toLocationResponses(List<Location> locations) {
        return locations.stream().map(ApiDtoMapper::toLocationResponse).toList();
    }

    private static Map<String, Integer> copyMap(Map<String, Integer> source) {
        if (source == null) {
            return Map.of();
        }
        return Collections.unmodifiableMap(new LinkedHashMap<>(source));
    }
}
