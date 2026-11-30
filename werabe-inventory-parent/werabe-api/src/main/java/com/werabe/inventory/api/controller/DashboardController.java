package com.werabe.inventory.api.controller;

import com.werabe.inventory.api.dto.dashboard.DashboardResponse;
import com.werabe.inventory.api.service.DashboardApiService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.sql.SQLException;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final DashboardApiService dashboardApiService;

    public DashboardController(DashboardApiService dashboardApiService) {
        this.dashboardApiService = dashboardApiService;
    }

    @GetMapping
    public DashboardResponse getDashboard() throws SQLException {
        return dashboardApiService.getDashboard();
    }
}
