package com.werabe.inventory.api.dto.employee;

/**
 * Minimal employee projection. Gender, phone, and email are deliberately
 * excluded from the API response.
 */
public record EmployeeResponse(
        int employeeId,
        String fullName,
        String position,
        int departmentId,
        String departmentName,
        String employeeType,
        String status
) {
}
