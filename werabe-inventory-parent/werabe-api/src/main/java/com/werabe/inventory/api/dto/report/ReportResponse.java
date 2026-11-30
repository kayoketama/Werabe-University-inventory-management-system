package com.werabe.inventory.api.dto.report;

import java.util.List;

/**
 * Explicit projection of a core tabular report.
 *
 * <p>Only the report identifier, column headings, and already-computed cell
 * values are returned. Core models, SQL, connection details, and user
 * credentials are never part of this response.</p>
 */
public record ReportResponse(
        String reportType,
        List<String> headers,
        List<List<String>> rows,
        int rowCount
) {
}
