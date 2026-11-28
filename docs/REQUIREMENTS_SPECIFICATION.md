# Software Requirements Specification (SRS) — Werabe University IMS

## 1. Functional Requirements
- **FR-01 Authentication & RBAC**: Users must authenticate with username/password verified via BCrypt; menus and actions must adapt to `ADMIN`, `INVENTORY_MANAGER`, `DEPARTMENT_MANAGER`, `STAFF`.
- **FR-02 Inventory Management**: Support unique `item_code`, category, department, supplier, unit price, quantity, min/max thresholds, condition, and automatic valuation (`quantity * unit_price`).
- **FR-03 Low Stock & Out of Stock Alerts**: Automatically flag items where `quantity <= min_stock_level` (`Low Stock`) and `quantity == 0` (`Out of Stock`).
- **FR-04 Stock & Procurement**: Purchases and Stock In atomically increment stock; Stock Out and Issuance atomically decrement stock and reject insufficient-stock requests.
- **FR-05 Asset Lifecycle**: Track issued items to employees/departments, automatically mark overdue returns, restore stock on return with before/after condition, and log damaged items with estimated loss.
- **FR-06 Requisitions**: Allow staff/departments to submit item requests and authorized managers to approve/reject/complete them.
- **FR-07 Reporting & Auditability**: Support 15 university reports (PDF, CSV, Print) and full immutable audit logging.

## 2. Non-Functional Requirements
- **Security**: PreparedStatements for all SQL; BCrypt password hashing; no raw SQL errors exposed to end users.
- **Performance**: Asynchronous JavaFX `Task<T>` loading; indexed MySQL columns; table pagination.
- **Usability**: Responsive JavaFX layout (`BorderPane`, `GridPane`, `ScrollPane`, `TableView`) with Light/Dark themes and subtle 3D elevation.
