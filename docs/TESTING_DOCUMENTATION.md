# Testing Documentation — Werabe University Inventory Management System

## 1. Unit Test Suite (`src/test/java`)
- `ValidationAndValuationTest`: Verifies email/phone/code validation, negative quantity/price rejection, `Item.recalculateStatusAndTotal()` valuation math, and low-stock/out-of-stock state transitions.
- `PasswordUtilTest`: Verifies BCrypt hash generation and password matching.

## 2. Integration & Functional Test Cases

| Test ID | Scenario | Expected Result |
| --- | --- | --- |
| TC-01 | Login with valid BCrypt credentials | Session starts, audit log `LOGIN` recorded, Dashboard loads |
| TC-02 | Login with wrong password | Displays `"Invalid username or password."`, access denied |
| TC-03 | Add duplicate `item_code` | Displays duplicate item code validation message |
| TC-04 | Stock Out exceeding available qty | Transaction rolled back, displays `"Insufficient stock."` |
| TC-05 | Record Purchase (10 × 5,000 ETB) | Total = 50,000.00 ETB, item quantity increases by 10 |
| TC-06 | Issue item & Return in Damaged state | Stock decrements on issue, restores on return with `Damaged` status |
| TC-07 | STAFF attempts to approve request | Action disabled in UI and blocked by `RequestService` RBAC check |
| TC-08 | Export PDF / CSV report | Generates formatted A4 landscape PDF or UTF-8 CSV file |
