# WUMS — Local NetBeans & Apache Derby Embedded Guide (Windows 10)

This guide covers running the **Werabe University Inventory Management System (WUMS)** completely locally in **Apache NetBeans** on **Windows 10** with **JDK 21** and **Apache Derby Embedded 10.17.1.0** — **no PowerShell scripts, no cloud services, and no backend server required.**

Existing **MySQL 8** support, the **Spring Boot REST API** (`werabe-inventory-parent/werabe-api`), and the **Swing client** (`desktop-swing`) remain intact inside the repository.

---

## 1. One-Click NetBeans Run (Recommended)

1. Extract `WUMS-DERBY-FINAL.zip` to a short local path (for example: `C:\Projects\WUMS-DERBY-FINAL`).
2. **If you already have an existing `werabe_inventory` database folder:**
   - Copy a backup first (e.g., `werabe_inventory_backup_YYYYMMDD`).
   - Close any running WUMS window and disconnect Derby in **NetBeans → Services → Databases**.
   - Place your existing `werabe_inventory` folder directly inside the project root (next to `pom.xml`).
3. Open **Apache NetBeans**.
4. Go to **File → Open Project...** and select the **project root folder** containing `pom.xml` and `nbactions.xml` (`Werabe University Inventory Management System`).
   - *(Alternatively, opening `werabe-inventory-parent/werabe-desktop` also includes an `nbactions.xml` configured for Derby Embedded.)*
5. Configure **JDK 21** (once):
   - Right-click the project → **Properties → Build → Compile**.
   - Set **Java Platform** to **JDK 21**.
6. Click the green **Run Project** button (or press **F6**).
   - NetBeans uses the included `nbactions.xml` to launch JavaFX (`javafx:run`) with:
     - `DB_TYPE=derby`
     - `DERBY_MODE=embedded`
     - `DERBY_DATABASE=werabe_inventory` (resolved consistently to `<project-root>\werabe_inventory`)
     - `DERBY_AUTO_INIT=true`
     - `WUMS_DEV_MODE=true`
   - Even running `Main.java` directly (**Run File**) defaults to local Derby Embedded whenever no explicit `DB_TYPE` or `db.properties` file overrides it.
7. Derby creates and initializes the database **only** if it does not exist yet. If your existing `werabe_inventory` directory is present, it connects without dropping tables or resetting data.
8. **Offline note:** The very first build on a new PC needs internet once to download Maven JARs into `%USERPROFILE%\.m2\repository`. Afterward, WUMS runs 100% offline (and you can enable **Tools → Options → Java → Maven → Work Offline** in NetBeans).

---

## 2. Administrator Login & Safe Password Recovery

- **Fresh Derby database (newly created from the updated SQL scripts):**
  - Username: `admin`
  - Seeded password: documented in `README.md` (`Werabe@2026`). Each of the 4 seeded accounts now uses a unique, verified BCrypt cost-10 (`$2a$10$`) hash compatible with `jbcrypt` 0.4.
- **Empty database with zero `ADMIN` accounts:**
  - The login screen automatically opens the one-time **Initial Administrator Setup** dialog.
- **Existing Derby database where `admin` fails to sign in (`Invalid username or password.`):**
  - Click **Recover Local Admin** right on the login screen (shown only in local Derby Embedded mode).
  - The dialog inspects your exact Derby path, existing `admin` user ID, role, status, user count, and inventory count.
  - Type `RESET-LOCAL-ADMIN`, choose a new password (min 8 chars), and confirm.
  - WUMS creates a **full online backup** (`werabe_inventory_backups\...`) first, updates **only** `users.password_hash` via parameterized SQL and `PasswordUtil` (BCrypt cost 10), verifies 1 row updated and BCrypt matches before committing, and leaves all other users and inventory records untouched.
  - *(Optional command-line equivalent: `.\reset-wums-admin.ps1 -DryRun` then `.\reset-wums-admin.ps1`.)*

---

## 3. Running Tests (NetBeans or Optional Scripts)

- **Inside NetBeans:** Right-click the project → **Test** (uses `nbactions.xml`).
- **Optional PowerShell scripts** (not required for normal NetBeans use):
  ```powershell
  .\test-wums-derby.ps1          # Runs root + multi-module Maven tests
  .\run-wums-derby.ps1           # Launches JavaFX with Derby Embedded
  .\reset-wums-admin.ps1 -DryRun # Inspects existing Derby admin safely
  ```

---

## 4. Existing MySQL & Multi-Module Notes

- MySQL production SQL (`database/werabe_inventory.sql`) is untouched.
- To run the Spring Boot API locally against the same Derby folder:
  ```powershell
  .\mvnw.cmd -f .\werabe-inventory-parent\pom.xml -pl werabe-api spring-boot:run "-Dspring-boot.run.profiles=derby"
  ```
- Both the desktop client and Spring Boot API resolve relative `DERBY_DATABASE=werabe_inventory` paths against the detected WUMS project root automatically.

---

## 5. Troubleshooting

| Symptom | Cause | Fix |
|---|---|---|
| `SQLState XSDB6` or `XJ040` | Another JVM already opened `werabe_inventory` | Close any other WUMS window and disconnect Derby in **NetBeans → Services → Databases**. Do not delete `db.lck` while running. |
| `Invalid username or password.` | Existing DB has an older/mismatched `admin` BCrypt hash | Check Caps Lock or click **Recover Local Admin** on the login screen (creates a backup first). |
| `java` / `JAVA_HOME` error | JDK 21 not selected in NetBeans | Set **Java Platform → JDK 21** in Project Properties and verify `JAVA_HOME`. |
| First Maven build fails offline | Dependencies not yet cached in `.m2` | Connect to internet once for initial Maven download, then switch NetBeans Maven to **Work Offline**. |
| `SQLState 42915` on `FK_REQ_APPROVER` | Older SQL script copy | Fixed in all 3 copies of `werabe_inventory_derby.sql` (`ON DELETE RESTRICT`). |
| Unexpected Derby engine detail | Derby diagnostic log | Check `derby.log` in the project root. |
