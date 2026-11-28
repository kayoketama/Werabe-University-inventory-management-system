# UML Use Case, Class & ER Diagram Specification

## 1. UML Use Case Description
- **Actors**:
  - `ADMIN`: Full access across all 17 modules, user/role provisioning, system settings, and audit logs.
  - `INVENTORY_MANAGER`: Inventory CRUD, purchases, suppliers, stock in/out, asset issuance/returns/damages, request fulfillment, reports.
  - `DEPARTMENT_MANAGER`: View department inventory, submit inventory requests, approve/reject departmental requests, view reports.
  - `STAFF`: View inventory availability, submit item requests, view assigned items.

- **Core Use Cases**:
  1. *Authenticate User* (BCrypt verification + Audit Log)
  2. *Manage Inventory Items* (Create, Update, Delete, Search, Filter, Paginate, Export)
  3. *Record Purchase & Auto-Restock* (Atomic purchase + purchase_items + stock increase)
  4. *Process Stock In / Stock Out* (Atomic ledger + balance check)
  5. *Issue & Return University Assets* (Overdue detection + condition tracking)
  6. *Request & Approval Workflow* (Submit -> Pending -> Approved/Rejected -> Completed)
  7. *Generate University Reports* (15 tabular reports + PDF/CSV/Print)

## 2. Class Diagram Summary
- **Models**: `User`, `Role`, `Category`, `Department`, `Employee`, `Supplier`, `Item`, `Purchase`, `PurchaseItem`, `StockTransaction`, `IssuedItem`, `ReturnedItem`, `DamagedItem`, `InventoryRequest`, `AuditLog`, `DashboardMetrics`.
- **Services**: `AuthenticationService`, `InventoryService`, `PurchaseService`, `StockService`, `IssueService`, `RequestService`, `ReportService`, `AuditService`.
- **DAOs**: Corresponding DAO per aggregate root using `DatabaseConnection`.

## 3. Entity-Relationship (ER) Summary
- `categories (1) ──── (*) items`
- `departments (1) ──── (*) employees`
- `departments (1) ──── (*) items`
- `suppliers (1) ──── (*) purchases`
- `purchases (1) ──── (*) purchase_items (*) ──── (1) items`
- `items (1) ──── (*) stock_transactions`
- `stock_transactions (1) ──── (0..1) stock_in / stock_out`
- `employees (1) ──── (*) issued_items ──── (0..1) returned_items`
- `departments (1) ──── (*) inventory_requests (1) ──── (*) request_items`
- `users (1) ──── (*) user_roles (*) ──── (1) roles (1) ──── (*) role_permissions (*) ──── (1) permissions`
- `users (1) ──── (*) audit_logs`
