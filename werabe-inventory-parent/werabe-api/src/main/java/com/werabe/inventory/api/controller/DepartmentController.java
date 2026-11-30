package com.werabe.inventory.api.controller;

import com.werabe.inventory.api.dto.department.DepartmentResponse;
import com.werabe.inventory.api.service.DepartmentApiService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.sql.SQLException;
import java.util.List;

@RestController
@RequestMapping("/api/departments")
public class DepartmentController {

    private final DepartmentApiService departmentApiService;

    public DepartmentController(DepartmentApiService departmentApiService) {
        this.departmentApiService = departmentApiService;
    }

    @GetMapping
    public List<DepartmentResponse> getDepartments() throws SQLException {
        return departmentApiService.getDepartments();
    }

    @GetMapping("/{id}")
    public DepartmentResponse getDepartment(@PathVariable int id) throws SQLException {
        return departmentApiService.getDepartment(id);
    }
}
