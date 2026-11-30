package com.werabe.inventory.api.service;

import com.werabe.inventory.api.exception.ResourceNotFoundException;
import com.werabe.inventory.api.validation.ApiInputValidator;
import com.werabe.inventory.dao.DepartmentDAO;
import com.werabe.inventory.dao.EmployeeDAO;
import com.werabe.inventory.dao.IssueDAO;
import com.werabe.inventory.dao.ItemDAO;
import com.werabe.inventory.dao.RequestDAO;
import com.werabe.inventory.dao.SupplierDAO;
import org.springframework.stereotype.Service;

import java.sql.SQLException;

/**
 * Checks referenced resources before a write reaches core JDBC logic.
 * Uses existing read-only DAO methods; it contains no business rules.
 */
@Service
public class ApiReferenceValidator {

    private final ItemDAO itemDAO;
    private final EmployeeDAO employeeDAO;
    private final DepartmentDAO departmentDAO;
    private final SupplierDAO supplierDAO;
    private final IssueDAO issueDAO;
    private final RequestDAO requestDAO;

    public ApiReferenceValidator(ItemDAO itemDAO,
                                 EmployeeDAO employeeDAO,
                                 DepartmentDAO departmentDAO,
                                 SupplierDAO supplierDAO,
                                 IssueDAO issueDAO,
                                 RequestDAO requestDAO) {
        this.itemDAO = itemDAO;
        this.employeeDAO = employeeDAO;
        this.departmentDAO = departmentDAO;
        this.supplierDAO = supplierDAO;
        this.issueDAO = issueDAO;
        this.requestDAO = requestDAO;
    }

    public void requireItem(int itemId) throws SQLException {
        ApiInputValidator.requirePositiveId(itemId, "itemId");
        if (itemDAO.findById(itemId).isEmpty()) {
            throw new ResourceNotFoundException("Item not found");
        }
    }

    public void requireEmployee(int employeeId) throws SQLException {
        ApiInputValidator.requirePositiveId(employeeId, "employeeId");
        boolean exists = employeeDAO.findAll().stream()
                .anyMatch(employee -> employee.getEmployeeId() == employeeId);
        if (!exists) {
            throw new ResourceNotFoundException("Employee not found");
        }
    }

    public void requireDepartment(int departmentId) throws SQLException {
        ApiInputValidator.requirePositiveId(departmentId, "departmentId");
        boolean exists = departmentDAO.findAll().stream()
                .anyMatch(department -> department.getDepartmentId() == departmentId);
        if (!exists) {
            throw new ResourceNotFoundException("Department not found");
        }
    }

    public void requireSupplier(Integer supplierId) throws SQLException {
        if (supplierId == null) {
            return;
        }
        ApiInputValidator.requirePositiveId(supplierId, "supplierId");
        boolean exists = supplierDAO.findAll().stream()
                .anyMatch(supplier -> supplier.getSupplierId() == supplierId);
        if (!exists) {
            throw new ResourceNotFoundException("Supplier not found");
        }
    }

    public void requireIssue(int issueId) throws SQLException {
        ApiInputValidator.requirePositiveId(issueId, "issueId");
        boolean exists = issueDAO.findAll().stream()
                .anyMatch(issue -> issue.getIssueId() == issueId);
        if (!exists) {
            throw new ResourceNotFoundException("Issue not found");
        }
    }

    public void requireRequest(int requestId) throws SQLException {
        ApiInputValidator.requirePositiveId(requestId, "requestId");
        boolean exists = requestDAO.findAll().stream()
                .anyMatch(request -> request.getRequestId() == requestId);
        if (!exists) {
            throw new ResourceNotFoundException("Request not found");
        }
    }
}
