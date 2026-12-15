# Werabe University Inventory Management System — Java Swing Desktop Client

A standalone **Java 21 Swing Desktop Frontend** (`desktop-swing/`) designed to run alongside the existing **React/Vite Web Frontend** against the **same Spring Boot REST API** and **MySQL database**.

## Architecture

```
React/Vite Web Frontend  ──┐
                           ├──► Spring Boot REST API ──► MySQL Database
Java Swing Desktop Client ─┘      (Bearer JWT Auth)
```

- **Zero direct MySQL/JDBC connection**: The Swing desktop client communicates strictly via HTTP/REST (`java.net.http.HttpClient` + Jackson) with the Spring Boot backend.
- **Preserves existing production stack**: The React/Vite frontend, Spring Boot API, and MySQL schema remain untouched.
- **Stateless JWT Authentication**: Authenticates via `POST /api/auth/login`, stores the bearer token solely in memory (`SessionContext`), and injects `Authorization: Bearer <token>` on every API request.
- **Role-Based Access Control (RBAC)**: Navigation and write controls adapt to `ADMIN`, `INVENTORY_MANAGER`, `DEPARTMENT_MANAGER`, and `STAFF`, while backend authorization remains authoritative.

## Configuration & Local Server Switching

The API base URL is resolved in the following priority order:

1. JVM system property: `-Dapi.base.url=http://localhost:18080`
2. OS environment variable: `API_BASE_URL` or `WERABE_API_BASE_URL`
3. Local `.env` file (see `.env.example`)
4. Remembered choice from the **Login screen Server URL selector** (`http://localhost:18080`, `http://localhost:8080`, `https://werabe-api-production.up.railway.app`, or custom URL)
5. Default classpath config (`src/main/resources/config/app.properties`): `https://werabe-api-production.up.railway.app`

Use the **Test** button on the Login screen to verify `/api/health` and `/api/health/db` before signing in, and press **F5** inside the main window at any time to force-refresh the active tab.

## Prerequisites

- **Java JDK 21** or higher
- **Apache Maven 3.9+**

## Build, Test, and Run Locally

From the `desktop-swing/` directory:

```bash
# Run unit and mock-API integration tests
mvn test

# Run directly via Maven
mvn exec:java

# Or launch pointed directly at your local Spring Boot API (port 18080 or 8080)
mvn exec:java -Dapi.base.url=http://localhost:18080

# Build executable shaded fat JAR
mvn clean package

# Launch packaged JAR
java -jar target/werabe-inventory-swing-1.0.0.jar
```

## Included Modules

1. **Login & Server Switcher** (`/api/auth/login`, `/api/health`, `/api/health/db`)
2. **Executive Dashboard** (`/api/dashboard`, KPIs, Department & Category charts, Low Stock Alerts, Recent Transactions)
3. **Inventory Items** (`/api/items`, Search, Category/Department/Status filters, CSV Export)
4. **Categories, Departments, Suppliers, Locations** (`/api/categories`, `/api/departments`, `/api/suppliers`, `/api/locations`)
5. **Stock In & Stock Out** (`/api/stock`, `/api/stock/in`, `/api/stock/out`)
6. **Inventory Requests** (`/api/requests` Submit, Approve, Reject, Complete)
7. **Issued, Returned & Damaged Items** (`/api/issues`, `/api/returns`, `/api/damaged-items`)
8. **Users & Roles Matrix** (`/api/users`, `/api/roles` — `ADMIN` only)
9. **Audit Logs** (`/api/reports/audit-log` / `/api/audit-logs`)
10. **Reports & Exports** (12 live report views + CSV Export + Print)
