# Apache Derby (Java DB) Integration Guide — WUMS

This guide explains how **Apache Derby (Java DB 10.17.1.0)** is integrated into the **Werabe University Inventory & Asset Management System (WUMS)** as an **optional local development and learning database**.

> **Important:** **MySQL 8** remains the **primary production database**. All existing MySQL schemas, REST API endpoints, Spring Boot security, React frontend, and Java Swing desktop client continue to work unchanged.

---

## 1. Architecture Overview

```text
React / Vite Frontend ──┐
                        ├──► Spring Boot REST API (werabe-api) ──► werabe-core (DAOs/Services)
Java Swing Desktop    ──┘        │
                                 ├── Default / Production: MySQL 8 (WERABE_DB_URL)
                                 └── Optional Local Dev:   Apache Derby (Embedded or Network Server)

JavaFX Desktop Client (root pom.xml) ──► DatabaseConnection
                                            ├── Default: MySQL 8
                                            └── Optional: Apache Derby (Embedded or Network Server)
```

- **Database schema**: `database/werabe_inventory_derby.sql` preserves all **22 tables**, primary keys, foreign keys, unique constraints, CHECK constraints (replacing MySQL `ENUM`), generated valuation columns (`total_value`, `line_total`), indexes, and seed dataset from `database/werabe_inventory.sql`.
- **Automatic initialization**: On first connection to an empty Derby database, `DatabaseInitializer` detects missing tables via `DatabaseMetaData` and automatically executes `werabe_inventory_derby.sql` inside a transaction. Existing tables and MySQL databases are never modified.
- **Cross-database SQL compatibility**: All MySQL-only clauses found in the DAO/report layer (`CURDATE()`, `GREATEST()`, `LIMIT`, `DATE_FORMAT()`, alias `HAVING` / `GROUP BY`, and bare `SELECT 1`) were converted to ANSI SQL / standard JDBC (`CURRENT_DATE`, `CASE WHEN`, `PreparedStatement.setMaxRows(...)`, Java `YearMonth` aggregation, and dialect-aware health check `SELECT 1 FROM SYSIBM.SYSDUMMY1`).

---

## 2. MySQL vs. Apache Derby

| Aspect | MySQL 8 (Primary / Production) | Apache Derby (Optional Local Dev) |
| --- | --- | --- |
| Purpose | Production, multi-user university deployment | Local development, NetBeans learning, offline testing |
| Server required | Yes (`mysqld`, port `3306`) | **Embedded**: No server · **Network**: Derby server (`1527`) |
| JDBC Driver | `com.mysql.cj.jdbc.Driver` | Embedded: `org.apache.derby.jdbc.EmbeddedDriver`<br>Network: `org.apache.derby.jdbc.ClientDriver` |
| JDBC URL | `jdbc:mysql://localhost:3306/werabe_inventory` | Embedded: `jdbc:derby:werabe_inventory;create=true`<br>Network: `jdbc:derby://localhost:1527/werabe_inventory;create=true` |
| Health query | `SELECT 1` | `SELECT 1 FROM SYSIBM.SYSDUMMY1` |
| Maven artifacts | `com.mysql:mysql-connector-j:8.4.0` | `org.apache.derby:{derby,derbyshared,derbytools,derbyclient}:10.17.1.0` |
| Auto-initialization | Manual import of `database/werabe_inventory.sql` | Automatic on first startup when empty |

---

## 3. Configuration & Switching Database Engines

### A. Spring Boot REST API (`werabe-api`)

**Default (Production MySQL — unchanged):**
```powershell
$env:WERABE_DB_URL="jdbc:mysql://localhost:3306/werabe_inventory?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
$env:WERABE_DB_USER="werabe_app"
$env:WERABE_DB_PASSWORD="YOUR_MYSQL_PASSWORD"
$env:WERABE_JWT_SECRET="REPLACE_WITH_32_PLUS_CHAR_SECRET"

java -jar werabe-inventory-parent/werabe-api/target/werabe-api-1.0.0.jar
```

**Apache Derby Embedded Mode (Spring Profile — recommended for local learning):**
```powershell
$env:WERABE_JWT_SECRET="LocalDevJwtSecretKeyForDerbyOnly2026!"

java -jar werabe-inventory-parent/werabe-api/target/werabe-api-1.0.0.jar --spring.profiles.active=derby
```

Or via environment variables:
```powershell
$env:DB_TYPE="derby"
$env:DERBY_MODE="embedded"
$env:DERBY_DATABASE="werabe_inventory"
$env:DERBY_USER=""
$env:DERBY_PASSWORD=""
$env:WERABE_JWT_SECRET="LocalDevJwtSecretKeyForDerbyOnly2026!"

java -jar werabe-inventory-parent/werabe-api/target/werabe-api-1.0.0.jar
```

**Apache Derby Network Server Mode (works directly with NetBeans Services → Databases):**
```powershell
$env:DB_TYPE="derby"
$env:DERBY_MODE="network"
$env:DERBY_HOST="localhost"
$env:DERBY_PORT="1527"
$env:DERBY_DATABASE="werabe_inventory"
$env:DERBY_USER="app"
$env:DERBY_PASSWORD="YOUR_LOCAL_DERBY_PASSWORD"
$env:WERABE_JWT_SECRET="LocalDevJwtSecretKeyForDerbyOnly2026!"

java -jar werabe-inventory-parent/werabe-api/target/werabe-api-1.0.0.jar --spring.profiles.active=derby
```

### B. JavaFX Desktop Client (`pom.xml` at repository root)

Copy `src/main/resources/config/db.properties.example` to `src/main/resources/config/db.properties` and set:
```properties
db.type=derby
derby.mode=embedded
derby.database=werabe_inventory
derby.autoInit=true
```
Administrators can also switch between **MySQL**, **Apache Derby (Embedded)**, and **Apache Derby (Network Server)** from **Settings → Database Connection** inside the JavaFX application and test the connection before saving.

### C. Java Swing Desktop Client (`desktop-swing/`)

The Swing client talks to the REST API (`werabe-api`) over HTTP/JWT — it requires **no changes** to use Derby! Start `werabe-api` with `--spring.profiles.active=derby`, open Swing Login, select `http://localhost:18080`, click **Test**, and sign in.

---

## 4. Apache NetBeans IDE Setup (Step by Step)

### Step 1: Enable or Install Apache Derby (Java DB)
- In NetBeans, open the **Services** window (`Ctrl + 5`) and expand **Databases**.
- If **Java DB** is listed, right-click **Java DB → Properties** and verify the **Java DB Installation** directory (e.g., `C:\derby` or your JDK/GlassFish `javadb` folder).
- If Java DB is not listed, download **Apache Derby 10.17.1.0** (`db-derby-10.17.1.0-bin.zip`) from the official Apache Derby site, extract it (e.g., `C:\derby`), and point NetBeans to it.

### Step 2: Register the Derby JDBC Driver
1. Right-click **Databases → Drivers → New Driver...**
2. Click **Add...** and select:
   - For **Network Server**: `derbyclient-10.17.1.0.jar` and `derbyshared-10.17.1.0.jar` (from `C:\derby\lib` or Maven cache `~/.m2/repository/org/apache/derby/`).
   - For **Embedded**: `derby-10.17.1.0.jar`, `derbytools-10.17.1.0.jar`, and `derbyshared-10.17.1.0.jar`.
3. Confirm Driver Class:
   - Network: `org.apache.derby.jdbc.ClientDriver`
   - Embedded: `org.apache.derby.jdbc.EmbeddedDriver`
4. Name it `Java DB (Network)` / `Java DB (Embedded)` and click **OK**.

### Step 3: Start Derby Server (for Network Mode) & Connect in Services → Databases
1. Right-click **Java DB → Start Server** (listens on `localhost:1527`).
2. To create the database from NetBeans: right-click **Java DB → Create Database...**
   - **Database Name**: `werabe_inventory`
   - **User Name**: `app`
   - **Password**: choose a local password
3. A new connection node `jdbc:derby://localhost:1527/werabe_inventory [app on APP]` appears under **Databases**. Right-click → **Connect**.

### Step 4: Initialize or Inspect Tables & Run SQL Queries
1. If connecting to a fresh database before launching WUMS, right-click the connection → **Execute Command...**, open `database/werabe_inventory_derby.sql`, and click **Run SQL** (`Ctrl + Shift + E`).
   *(If WUMS started first with `DERBY_AUTO_INIT=true`, the tables are already created!)*
2. Expand `jdbc:derby://localhost:1527/werabe_inventory → APP → Tables` to inspect all 22 tables (`ROLES`, `USERS`, `ITEMS`, `CATEGORIES`, `DEPARTMENTS`, `LOCATIONS`, `SUPPLIERS`, `PURCHASES`, `STOCK_TRANSACTIONS`, `ISSUED_ITEMS`, `RETURNED_ITEMS`, `DAMAGED_ITEMS`, `INVENTORY_REQUESTS`, `AUDIT_LOGS`, etc.).
3. Right-click any table → **View Data...** or **Execute Command...** to run queries such as:
   ```sql
   SELECT item_code, item_name, quantity, unit_price, total_value, status
   FROM items
   ORDER BY item_code;
   ```

### Step 5: Connect the WUMS Application in NetBeans
- **Spring Boot API**: In `werabe-api` Project Properties → **Run**, add VM/Program argument `--spring.profiles.active=derby` (and set `DERBY_MODE=network`, `DERBY_USER`, `DERBY_PASSWORD`, `WERABE_JWT_SECRET` in Environment Variables).
- **JavaFX Desktop**: Run root project `pom.xml`, then select **Apache Derby (Embedded)** or **Apache Derby (Network Server)** in **Settings → Database Connection**.

---

## 5. Build & Test Commands

```bash
# Build backend multi-module project (werabe-core + werabe-api) and run all unit/Derby tests
./mvnw -f werabe-inventory-parent/pom.xml clean test
./mvnw -f werabe-inventory-parent/pom.xml clean package

# Build & test root JavaFX desktop module
./mvnw test

# Launch JavaFX desktop client
./mvnw javafx:run

# Run Spring Boot API with Apache Derby (local dev)
java -jar werabe-inventory-parent/werabe-api/target/werabe-api-1.0.0.jar --spring.profiles.active=derby

# Verify health endpoints (browser or curl)
curl http://localhost:18080/api/health
curl http://localhost:18080/api/health/db
```

---

## 6. Troubleshooting Common Errors

| Error / Symptom | Cause | Fix |
| --- | --- | --- |
| `Another instance of Derby may have already booted the database` (`SQLState XJ040`) | Embedded Derby only allows **one JVM** to open a database directory at a time (e.g., NetBeans viewer + running app both using Embedded mode). | Disconnect NetBeans from the Embedded DB before running WUMS, **or** switch to **Derby Network Server mode (`DERBY_MODE=network`)** so both NetBeans and WUMS can connect simultaneously. |
| `Connection refused` on port `1527` | Derby Network Server is not started. | In NetBeans: **Services → Databases → Java DB → Start Server**, or run `startNetworkServer`. |
| `No suitable driver found for jdbc:derby:...` | Missing Derby driver JARs on classpath. | Run `mvn clean package` so `derby`, `derbyshared`, `derbytools`, and `derbyclient` (`10.17.1.0`) are downloaded from Maven Central. |
| `WERABE_DB_URL is required when running with MySQL` | Default `mysql` profile started without MySQL env vars. | Either supply `WERABE_DB_URL`, `WERABE_DB_USER`, `WERABE_DB_PASSWORD`, or pass `--spring.profiles.active=derby` / `DB_TYPE=derby`. |
| `Table/View 'ROLES' does not exist` | Connected to wrong Derby schema or `DERBY_AUTO_INIT=false`. | Ensure `DERBY_AUTO_INIT=true`, or run `database/werabe_inventory_derby.sql` inside your active schema (`APP`). |
| `401` on seed account login | Default seed password hash does not match password typed. | Rotate/reset the password cleanly using `AuthenticationService.changePassword(...)` or update the user's BCrypt hash in `USERS`. |
