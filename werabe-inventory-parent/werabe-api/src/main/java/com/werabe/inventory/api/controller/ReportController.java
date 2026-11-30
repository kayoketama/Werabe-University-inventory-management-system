package com.werabe.inventory.api.controller;

import com.werabe.inventory.api.dto.dashboard.DashboardResponse;
import com.werabe.inventory.api.dto.report.ReportResponse;
import com.werabe.inventory.api.service.ReportApiService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.sql.SQLException;
import java.util.Map;

/**
 * Read-only report endpoints. Authentication and authorization are enforced by
 * the existing security filter chain and the API report facade.
 */
@RestController
@RequestMapping("/api/reports")
public class ReportController {

    private final ReportApiService reportApiService;

    public ReportController(ReportApiService reportApiService) {
        this.reportApiService = reportApiService;
    }

    @GetMapping("/dashboard")
    public DashboardResponse getDashboard(@RequestParam Map<String, String> query)
            throws SQLException {
        return reportApiService.getDashboard(query);
    }

    @GetMapping("/{reportSlug}")
    public ReportResponse getReport(@PathVariable String reportSlug,
                                    @RequestParam Map<String, String> query)
            throws SQLException {
        return reportApiService.getReport(reportSlug, query);
    }
}
