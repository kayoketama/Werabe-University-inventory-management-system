package com.werabe.inventory.api.controller;

import com.werabe.inventory.api.dto.employee.EmployeeResponse;
import com.werabe.inventory.api.service.EmployeeApiService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.sql.SQLException;
import java.util.List;

@RestController
@RequestMapping("/api/employees")
public class EmployeeController {

    private final EmployeeApiService employeeApiService;

    public EmployeeController(EmployeeApiService employeeApiService) {
        this.employeeApiService = employeeApiService;
    }

    @GetMapping
    public List<EmployeeResponse> getEmployees() throws SQLException {
        return employeeApiService.getEmployees();
    }

    @GetMapping("/{id}")
    public EmployeeResponse getEmployee(@PathVariable int id) throws SQLException {
        return employeeApiService.getEmployee(id);
    }
}
