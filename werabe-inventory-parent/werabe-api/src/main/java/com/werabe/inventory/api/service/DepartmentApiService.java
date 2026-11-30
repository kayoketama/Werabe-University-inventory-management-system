package com.werabe.inventory.api.service;

import com.werabe.inventory.api.dto.department.DepartmentResponse;
import com.werabe.inventory.api.exception.ResourceNotFoundException;
import com.werabe.inventory.api.mapper.ApiDtoMapper;
import com.werabe.inventory.dao.DepartmentDAO;
import org.springframework.stereotype.Service;

import java.sql.SQLException;
import java.util.List;

/**
 * API facade over the framework-neutral department DAO. Single-department
 * lookups are resolved from findAll() because the core DAO has no findById().
 */
@Service
public class DepartmentApiService {

    private final DepartmentDAO departmentDAO;

    public DepartmentApiService(DepartmentDAO departmentDAO) {
        this.departmentDAO = departmentDAO;
    }

    public List<DepartmentResponse> getDepartments() throws SQLException {
        return ApiDtoMapper.toDepartmentResponses(departmentDAO.findAll());
    }

    public DepartmentResponse getDepartment(int departmentId) throws SQLException {
        return departmentDAO.findAll().stream()
                .filter(department -> department.getDepartmentId() == departmentId)
                .findFirst()
                .map(ApiDtoMapper::toDepartmentResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Department not found"));
    }
}
