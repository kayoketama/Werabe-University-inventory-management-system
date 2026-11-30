package com.werabe.inventory.api.service;

/**
 * Public report identifiers mapped to the exact report cases already supported
 * by the framework-neutral core {@code ReportService}.
 *
 * <p>The API never forwards a client-supplied report name to core queries. An
 * unknown identifier is rejected before any database access.</p>
 */
public enum ReportType {

    INVENTORY("inventory", "Complete Inventory Report"),
    INVENTORY_BY_DEPARTMENT("inventory-by-department", "Inventory by Department"),
    DEPARTMENT_INVENTORY("department-inventory", "Department Inventory Report"),
    INVENTORY_BY_CATEGORY("inventory-by-category", "Inventory by Category"),
    LOW_STOCK("low-stock", "Low Stock Report"),
    OUT_OF_STOCK("out-of-stock", "Out of Stock Report"),
    STOCK_IN("stock-in", "Stock In Report"),
    STOCK_OUT("stock-out", "Stock Out Report"),
    PURCHASES("purchases", "Purchase Report"),
    SUPPLIER_PURCHASES("supplier-purchases", "Supplier Purchase Report"),
    ISSUES("issues", "Issued Items Report"),
    RETURNS("returns", "Returned Items Report"),
    DAMAGED_ITEMS("damaged-items", "Damaged Items Report"),
    VALUATION("valuation", "Inventory Valuation Report"),
    AUDIT_LOG("audit-log", "Audit Log Report");

    private final String slug;
    private final String coreReportType;

    ReportType(String slug, String coreReportType) {
        this.slug = slug;
        this.coreReportType = coreReportType;
    }

    public String slug() {
        return slug;
    }

    public String coreReportType() {
        return coreReportType;
    }

    public static ReportType fromSlug(String slug) {
        for (ReportType candidate : values()) {
            if (candidate.slug.equals(slug)) {
                return candidate;
            }
        }
        throw new IllegalArgumentException("Unsupported report type");
    }
}
