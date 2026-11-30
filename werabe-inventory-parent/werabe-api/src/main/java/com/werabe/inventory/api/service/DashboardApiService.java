package com.werabe.inventory.api.service;

import com.werabe.inventory.api.dto.dashboard.DashboardResponse;
import com.werabe.inventory.api.mapper.ApiDtoMapper;
import com.werabe.inventory.service.ReportService;
import org.springframework.stereotype.Service;

import java.sql.SQLException;

/**
 * API facade over the framework-neutral dashboard/report service.
 */
@Service
public class DashboardApiService {

    private final ReportService reportService;

    public DashboardApiService(ReportService reportService) {
        this.reportService = reportService;
    }

    public DashboardResponse getDashboard() throws SQLException {
        return ApiDtoMapper.toDashboardResponse(reportService.getDashboardMetrics());
    }
}
