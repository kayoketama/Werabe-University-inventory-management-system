package com.werabe.inventory.api.service;

import com.werabe.inventory.api.dto.dashboard.DashboardResponse;
import com.werabe.inventory.api.dto.report.ReportResponse;
import com.werabe.inventory.api.mapper.ApiDtoMapper;
import com.werabe.inventory.service.ReportService;
import org.springframework.stereotype.Service;

import java.sql.SQLException;
import java.util.Map;

/**
 * API facade over the framework-neutral core report service.
 *
 * <p>Authorization and request-shape validation happen here, before any
 * database access. All report queries and data remain in werabe-core.</p>
 */
@Service
public class ReportApiService {

    private final ReportService reportService;
    private final ReportAccessGuard reportAccessGuard;

    public ReportApiService(ReportService reportService,
                            ReportAccessGuard reportAccessGuard) {
        this.reportService = reportService;
        this.reportAccessGuard = reportAccessGuard;
    }

    public DashboardResponse getDashboard(Map<String, String> query) throws SQLException {
        reportAccessGuard.requireReportAccess();
        validateNoQueryParameters(query);
        return ApiDtoMapper.toDashboardResponse(reportService.getDashboardMetrics());
    }

    public ReportResponse getReport(String reportSlug, Map<String, String> query)
            throws SQLException {
        reportAccessGuard.requireReportAccess();
        ReportType reportType = ReportType.fromSlug(reportSlug);
        validateNoQueryParameters(query);
        return ApiDtoMapper.toReportResponse(
                reportType.slug(),
                reportService.generateReport(reportType.coreReportType()));
    }

    /**
     * No core report currently supports filters, pagination, or ID parameters.
     * Rejecting unknown parameters prevents unsupported input from being
     * silently ignored or reaching the database.
     */
    private void validateNoQueryParameters(Map<String, String> query) {
        if (query != null && !query.isEmpty()) {
            throw new IllegalArgumentException("Report query parameters are not supported");
        }
    }
}
