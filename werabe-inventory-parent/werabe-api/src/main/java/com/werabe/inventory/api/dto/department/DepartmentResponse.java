package com.werabe.inventory.api.dto.department;

/**
 * Public department projection. The contact field from the core model is
 * intentionally omitted.
 */
public record DepartmentResponse(
        int departmentId,
        String departmentName,
        String departmentCode,
        String facultyCollege,
        String headOfDepartment,
        String location
) {
}
