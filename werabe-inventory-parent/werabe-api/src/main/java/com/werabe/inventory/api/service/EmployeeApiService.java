package com.werabe.inventory.api.service;

import com.werabe.inventory.api.dto.employee.EmployeeResponse;
import com.werabe.inventory.api.exception.ResourceNotFoundException;
import com.werabe.inventory.api.mapper.ApiDtoMapper;
import com.werabe.inventory.dao.EmployeeDAO;
import org.springframework.stereotype.Service;

import java.sql.SQLException;
import java.util.List;

/**
 * API facade over the framework-neutral employee DAO. Single-employee
 * lookups are resolved from findAll() because the core DAO has no findById().
 */
@Service
public class EmployeeApiService {

    private final EmployeeDAO employeeDAO;

    public EmployeeApiService(EmployeeDAO employeeDAO) {
        this.employeeDAO = employeeDAO;
    }

    public List<EmployeeResponse> getEmployees() throws SQLException {
        return ApiDtoMapper.toEmployeeResponses(employeeDAO.findAll());
    }

    public EmployeeResponse getEmployee(int employeeId) throws SQLException {
        return employeeDAO.findAll().stream()
                .filter(employee -> employee.getEmployeeId() == employeeId)
                .findFirst()
                .map(ApiDtoMapper::toEmployeeResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found"));
    }
}
