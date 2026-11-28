# System Architecture — Werabe University Inventory Management System

## 1. Architectural Pattern
The system follows a strict **4-Tier Layered MVC + Service + DAO Architecture**:

1. **Presentation Layer (`fxml/` + `css/` + `controller/`)**
   - Scene Builder-compatible FXML views decoupled from business logic.
   - CSS3 stylesheets (`style.css`, `login.css`, `dashboard.css`) implementing subtle 3D elevation, drop shadows, glassmorphism login panels, and Light/Dark mode tokens.
   - Controllers use JavaFX `Task<T>` worker threads for database I/O so the JavaFX Application Thread remains responsive.

2. **Service Layer (`com.werabe.inventory.service`)**
   - Enforces domain rules (e.g., duplicate item codes, non-negative quantities/prices, sufficient stock checks, RBAC approval guards).
   - Coordinates multi-step workflows and triggers `AuditService` logging on every sensitive operation.

3. **Data Access Layer (`com.werabe.inventory.dao`)**
   - Implements the DAO pattern over JDBC (`PreparedStatement` exclusively to eliminate SQL injection).
   - Multi-table operations (`PurchaseDAO.recordPurchaseAtomic`, `StockDAO.recordStockIn/Out`, `IssueDAO.issueItemAtomic`, `ReturnDAO.recordReturnAtomic`, `DamagedItemDAO.recordDamageAtomic`) execute inside explicit ACID JDBC transactions (`conn.setAutoCommit(false)` with `commit()` / `rollbackQuietly()`).

4. **Database Layer (`database/werabe_inventory.sql`)**
   - Normalized MySQL 8 InnoDB schema with foreign keys, unique constraints, `CHECK` constraints, generated `total_value` column, and targeted indexes.

## 2. Security Architecture
- Passwords hashed with **BCrypt** (`PasswordUtil`, cost factor 10).
- Role-based access control enforced both in `MainLayoutController` (UI visibility) and in `Service` classes (`SessionManager.hasPermission(...)`).
- Database credentials externalized to `db.properties` or environment variables (`WERABE_DB_URL`, `WERABE_DB_USER`, `WERABE_DB_PASSWORD`).
