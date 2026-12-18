# WUMS — Apache Derby Embedded Setup & Run Guide (Windows 10)

This guide covers running the **Werabe University Inventory Management System (WUMS)** JavaFX desktop application and test suite on **Windows 10** with **JDK 21** and **Apache Derby Embedded 10.17.1.0**.

Existing **MySQL 8** support, the **Spring Boot REST API** (`werabe-inventory-parent/werabe-api`), and the **Swing client** (`desktop-swing`) remain intact and unchanged.

---

## 1. Prerequisites

1. **Windows 10** (64-bit)
2. **JDK 21** (Eclipse Temurin, Oracle JDK 21, or Microsoft Build of OpenJDK 21)
3. Verify Java and `JAVA_HOME` in PowerShell:

```powershell
java -version
echo $env:JAVA_HOME
```

If `JAVA_HOME` is unset, point it to your JDK 21 folder (adjust the path to match your installation):

```powershell
$env:JAVA_HOME = "C:\Program Files\Eclipse Adoptium\jdk-21.0.5.11-hotspot"
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
```

Maven does **not** need to be installed globally — the included Maven Wrapper (`mvnw.cmd`) is used automatically.

---

## 2. Extract the Project Safely

1. Extract `WUMS-DERBY-FINAL.zip` into a short path without special characters (for example: `C:\Projects\WUMS-DERBY-FINAL`).
2. **If you already have an existing `werabe_inventory` database folder:**
   - **Make a backup copy first** (e.g., copy `werabe_inventory` to `werabe_inventory_backup_YYYYMMDD`).
   - Close any running WUMS window and disconnect Derby in NetBeans Services so no lock (`db.lck`) is held.
   - Copy your existing `werabe_inventory` folder into the project root (next to `pom.xml` and `run-wums-derby.ps1`).
   - Never delete or replace `werabe_inventory` unless you intentionally want a brand-new empty database.

---

## 3. Run the Maven Test Suite

Open PowerShell in the extracted project root and run:

```powershell
.\test-wums-derby.ps1
```

You can also target a single Maven layout:

```powershell
# Standalone JavaFX desktop project (root pom.xml)
.\test-wums-derby.ps1 -Scope root

# Multi-module parent (werabe-core, werabe-desktop, werabe-api)
.\test-wums-derby.ps1 -Scope multi
```

Equivalent direct Maven Wrapper commands:

```powershell
.\mvnw.cmd clean test
.\mvnw.cmd -f .\werabe-inventory-parent\pom.xml clean test
```

> If PowerShell blocks script execution, run only for the current session:
> ```powershell
> Set-ExecutionPolicy -Scope Process -ExecutionPolicy Bypass
> ```

---

## 4. Launch the JavaFX Desktop App (Derby Embedded)

```powershell
.\run-wums-derby.ps1
```

This script sets:
- `DB_TYPE=derby`
- `DERBY_MODE=embedded`
- `DERBY_DATABASE=werabe_inventory`
- `DERBY_AUTO_INIT=true`
- `WUMS_DEV_MODE=true`

and launches:

```powershell
.\mvnw.cmd javafx:run
```

To point at a different Derby directory without modifying your default folder:

```powershell
.\run-wums-derby.ps1 -DatabasePath "werabe_inventory_dev"
```

---

## 5. First-Run Setup & Safe Administrator Password Recovery

- **Default seeded accounts (fresh Derby databases):** All three copies of `werabe_inventory_derby.sql` now contain freshly verified BCrypt cost-10 (`$2a$10$`) hashes matching the documented credentials in `README.md` (with a unique salt per account).
- **Existing database whose `admin` password does not match:** Do **not** delete or recreate `werabe_inventory`. First inspect the resolved database path and admin record without modifying anything:

  ```powershell
  .\reset-wums-admin.ps1 -DryRun
  ```

  Then safely reset **only** `password_hash` for `admin` (creates an online Derby backup before updating, uses `PasswordUtil.java` / jBCrypt cost 10, verifies exactly 1 row updated, and preserves all other users and inventory records):

  ```powershell
  .\reset-wums-admin.ps1
  ```

- **Fresh/empty database (0 admin accounts):** `DatabaseInitializer` creates all 22 Derby tables, seeds roles and permissions idempotently, and the login screen offers the one-time **Initial Administrator Setup** dialog (or honors `WUMS_INIT_ADMIN_PASSWORD`).
- **Existing database (admin account already exists):** Startup initialization never overwrites existing user records or password hashes.

---

## 6. Running the Multi-Module Spring Boot API with Derby

If you also want to run the REST API locally against Derby (instead of MySQL):

```powershell
.\mvnw.cmd -f .\werabe-inventory-parent\pom.xml -pl werabe-api spring-boot:run "-Dspring-boot.run.profiles=derby"
```

Both the JavaFX desktop client and Spring Boot API now resolve relative `DERBY_DATABASE=werabe_inventory` paths against the detected WUMS project root automatically so they point to the same database directory.

For production MySQL, continue using the existing MySQL profile/configuration (`database/werabe_inventory.sql` is untouched).

---

## 7. NetBeans / VS Code Notes

- **Important:** Apache Derby Embedded allows **only one JVM process** to boot a database directory at a time.
- If you inspect `werabe_inventory` inside **NetBeans Services -> Databases**, **disconnect it before** launching `.\run-wums-derby.ps1`.
- When running inside NetBeans, open either the root `pom.xml` (standalone JavaFX) or `werabe-inventory-parent/pom.xml` (multi-module), and configure the same environment variables listed in Section 4.

---

## 8. Troubleshooting

| Symptom | Cause | Fix |
|---|---|---|
| `'java' was not found` or Maven Wrapper fails on `JAVA_HOME` | JDK 21 missing from `PATH` / `JAVA_HOME` unset | Install JDK 21 and set `JAVA_HOME` + `PATH` (Section 1). |
| `SQLState XSDB6` or `XJ040` | Another JVM process already opened `./werabe_inventory` | Close any other WUMS instance and disconnect Derby in NetBeans Services. Do not delete `db.lck` while another process is running. |
| `SQLState 42915` on `FK_REQ_APPROVER` | Older Derby SQL script had `ON DELETE SET NULL` conflicting with `FK_REQ_USER` | Fixed in all 3 copies of `werabe_inventory_derby.sql` (now `ON DELETE RESTRICT`). Re-verify using the SQL files from this package. |
| `SQLState 42X05` (Table/View does not exist) | Partial/uninitialized database with `DERBY_AUTO_INIT=false` | Set `DERBY_AUTO_INIT=true` (handled automatically by `run-wums-derby.ps1`). |
| Maven download error | First run requires internet to download artifacts | Verify internet connection or proxy settings and re-run `.\mvnw.cmd`. |
| Unexpected Derby engine error | Engine diagnostic written to log | Inspect `derby.log` in the project root. |
