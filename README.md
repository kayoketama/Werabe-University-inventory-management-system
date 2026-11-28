# Werabe University Inventory Management System

A modern, enterprise-grade desktop Inventory & Asset Management System engineered specifically for **Werabe University** using **Java 21**, **JavaFX 21**, **Scene Builder-compatible FXML**, **MySQL 8**, and **JDBC** following clean **MVC + Service + DAO** architecture.

---

## Features

- **Role-Based Authentication & Security**: BCrypt password hashing, session management, and fine-grained RBAC across `ADMIN`, `INVENTORY_MANAGER`, `DEPARTMENT_MANAGER`, and `STAFF`.
- **Executive 3D-Inspired Dashboard**: 8 dynamic KPI cards (Total Items, Available, Issued, Low Stock, Damaged, Departments, Suppliers, Total Inventory Value in ETB), 4 interactive JavaFX charts (Bar, Pie, Line, Area), Low Stock Alerts, and Recent Transactions.
- **Complete Inventory Registry**: Full CRUD, duplicate item code prevention, automatic valuation (`Quantity × Unit Price`), automatic status computation (`Available`, `Low Stock`, `Out of Stock`, `Issued`, `Damaged`), pagination, search, filtering, and CSV/PDF export.
- **Categories, Departments, Employees & Suppliers**: Normalized master data management tailored to Werabe University's colleges and directorates.
- **Purchasing & Stock Movements**: Transactional `Purchase` recording (`Total Amount = Quantity × Unit Price`), `Stock In`, and `Stock Out` with automatic stock quantity updates and insufficient-stock protection.
- **Asset Issuance, Returns & Damage Tracking**: Track issued university equipment, detect overdue returns automatically, record return condition (`Before`/`After`), and log damaged items with estimated financial loss.
- **Department Requisition Workflow**: Staff/Department Managers submit requests; authorized managers/admins approve, reject, or fulfill them.
- **15 Enterprise Reports**: Complete Inventory, By Department, By Category, Low Stock, Out of Stock, Stock In, Stock Out, Purchases, Issued Items, Returned Items, Damaged Items, Valuation, Department Inventory, Supplier Purchases, and Audit Log reports with PDF export, CSV export, and Printing.
- **Comprehensive Audit Trail**: Every login, logout, inventory edit, stock movement, issuance, return, and request decision is logged with user, date, time, and description.

---

## Technologies

| Layer | Technology |
| --- | --- |
| Language & Runtime | Java 21 (LTS) |
| Desktop UI | JavaFX 21 (FXML + CSS3) |
| Icons | Ikonli FontAwesome 5 Pack |
| Database | MySQL 8.0+ |
| Connectivity | JDBC (`mysql-connector-j`) with `PreparedStatement` |
| Security | `jbcrypt` (BCrypt cost 10) |
| Reporting & Export | OpenPDF (PDF), RFC-4180 CSV, JavaFX `PrinterJob` |
| Build & Dependency | Apache Maven 3.9+ |
| Testing | JUnit 5 |

---

## System Requirements

- **JDK**: Oracle JDK 21 or Eclipse Temurin 21+
- **Maven**: Apache Maven 3.9+
- **Database**: MySQL Server 8.0+
- **OS**: Windows 10/11, macOS 13+, or Linux (Ubuntu 22.04+)
- **RAM**: 4 GB minimum (8 GB recommended)

---

## Installation

1. Clone or extract the project directory.
2. Ensure **JDK 21**, **Maven**, and **MySQL 8.0+** are installed and on your `PATH`.
3. Import the database schema and seed dataset (see Database Configuration below).
4. Copy `src/main/resources/config/db.properties.example` to `src/main/resources/config/db.properties` and update your MySQL credentials.

---

## Database Configuration

1. Open MySQL client or MySQL Workbench and run:
   ```sql
   SOURCE database/werabe_inventory.sql;
   ```
   Or from terminal:
   ```bash
   mysql -u root -p < database/werabe_inventory.sql
   ```
2. Configure connection settings via `src/main/resources/config/db.properties` or environment variables:
   - `WERABE_DB_URL`
   - `WERABE_DB_USER`
   - `WERABE_DB_PASSWORD`

---

## How to Run

Compile and launch the JavaFX application using Maven:

```bash
mvn clean javafx:run
```

To run the unit test suite:

```bash
mvn test
```

*(Note: In the AI Studio web preview environment, an interactive TypeScript/React twin of the Werabe University Inventory Management System and a Java Source & Documentation Explorer run on port 3000 so you can test every workflow directly in the browser.)*

---

## Default Login Credentials

Seeded via `database/werabe_inventory.sql` (BCrypt-hashed in MySQL; never hardcoded in Java source code):

| Role | Username | Initial Seed Password |
| --- | --- | --- |
| Administrator | `admin` | `Werabe@2026` |
| Inventory Manager | `inv_manager` | `Werabe@2026` |
| Department Manager (CS) | `dept_cs` | `Werabe@2026` |
| Staff (Lab Technician) | `staff_lab` | `Werabe@2026` |

> **Security Note**: Change all default passwords immediately after first login via **Settings -> Account Security**.

---

## Screenshots Section

- **3D Glassmorphism Login Screen**: Deep navy gradient backdrop, centered frosted glass login card, Werabe University crest, show/hide password toggle, and Remember Me persistence.
- **Executive Dashboard**: 8 KPI summary cards, 4 interactive charts (Department Bar, Category Pie, Stock In/Out Line, Monthly Activity Area), Low Stock Alerts, and Recent Transactions.
- **Module Workspaces**: Modern responsive `TableView` grids with live search, filtering, pagination, and Light/Dark theme switching.

---

## Database Structure

Normalized MySQL 8 schema (`database/werabe_inventory.sql`) containing 22 tables:
`roles`, `permissions`, `role_permissions`, `users`, `user_roles`, `categories`, `departments`, `locations`, `employees`, `suppliers`, `items`, `purchases`, `purchase_items`, `stock_transactions`, `stock_in`, `stock_out`, `issued_items`, `returned_items`, `damaged_items`, `inventory_requests`, `request_items`, `audit_logs`.

---

## Project Architecture

Clean layered **MVC + Service + DAO** architecture:
- `com.werabe.inventory.config` — JDBC connection management & RBAC `SessionManager`
- `com.werabe.inventory.model` — POJO domain entities & computed valuation logic
- `com.werabe.inventory.dao` — Parameterized `PreparedStatement` & atomic JDBC transactions
- `com.werabe.inventory.service` — Business rules, validation, RBAC checks, & audit logging
- `com.werabe.inventory.controller` — JavaFX FXML controllers with async `Task<T>` loading
- `com.werabe.inventory.util` — BCrypt, validation, alerts, PDF/CSV export, animations

---

## Future Improvements

- Barcode / QR asset tag scanning via USB scanner integration
- Automated email/SMS low-stock notifications for procurement officers
- Multi-campus warehouse transfer workflow
- Depreciation schedule tracking for capital university equipment

---

## Authors

**Werabe University — Software Engineering & ICT Directorate**
