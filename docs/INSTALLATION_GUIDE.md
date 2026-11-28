# Installation Guide — Werabe University Inventory Management System

## Step 1: Prerequisites
1. Install **Java Development Kit (JDK) 21** and verify:
   ```bash
   java -version
   ```
2. Install **Apache Maven 3.9+** and verify:
   ```bash
   mvn -version
   ```
3. Install **MySQL Server 8.0+** and ensure the `mysql` service is running on port `3306`.

## Step 2: Provision the MySQL Database
Run the schema and seed script:
```bash
mysql -u root -p < database/werabe_inventory.sql
```
Create a dedicated application user (recommended):
```sql
CREATE USER 'werabe_app'@'localhost' IDENTIFIED BY 'YourStrongPassword!';
GRANT ALL PRIVILEGES ON werabe_inventory.* TO 'werabe_app'@'localhost';
FLUSH PRIVILEGES;
```

## Step 3: Configure Database Properties
Copy the template configuration file:
```bash
cp src/main/resources/config/db.properties.example src/main/resources/config/db.properties
```
Edit `src/main/resources/config/db.properties` with your MySQL username and password, or set environment variables:
```bash
export WERABE_DB_URL="jdbc:mysql://localhost:3306/werabe_inventory?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
export WERABE_DB_USER="werabe_app"
export WERABE_DB_PASSWORD="YourStrongPassword!"
```

## Step 4: Build & Launch
```bash
mvn clean compile
mvn javafx:run
```
