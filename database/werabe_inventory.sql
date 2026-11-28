-- ============================================================================
-- WERABE UNIVERSITY INVENTORY MANAGEMENT SYSTEM
-- Normalized MySQL 8.0+ Database Schema & Seed Data
-- ============================================================================

CREATE DATABASE IF NOT EXISTS werabe_inventory
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE werabe_inventory;

-- Disable FK checks temporarily for clean schema rebuild if re-run
SET FOREIGN_KEY_CHECKS = 0;

DROP TABLE IF EXISTS audit_logs;
DROP TABLE IF EXISTS request_items;
DROP TABLE IF EXISTS inventory_requests;
DROP TABLE IF EXISTS damaged_items;
DROP TABLE IF EXISTS returned_items;
DROP TABLE IF EXISTS issued_items;
DROP TABLE IF EXISTS stock_out;
DROP TABLE IF EXISTS stock_in;
DROP TABLE IF EXISTS stock_transactions;
DROP TABLE IF EXISTS purchase_items;
DROP TABLE IF EXISTS purchases;
DROP TABLE IF EXISTS items;
DROP TABLE IF EXISTS suppliers;
DROP TABLE IF EXISTS employees;
DROP TABLE IF EXISTS locations;
DROP TABLE IF EXISTS departments;
DROP TABLE IF EXISTS categories;
DROP TABLE IF EXISTS user_roles;
DROP TABLE IF EXISTS users;
DROP TABLE IF EXISTS role_permissions;
DROP TABLE IF EXISTS permissions;
DROP TABLE IF EXISTS roles;

SET FOREIGN_KEY_CHECKS = 1;

-- ============================================================================
-- 1. SECURITY & RBAC TABLES
-- ============================================================================

CREATE TABLE roles (
    role_id INT AUTO_INCREMENT PRIMARY KEY,
    role_name VARCHAR(50) NOT NULL UNIQUE,
    description VARCHAR(255) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

CREATE TABLE permissions (
    permission_id INT AUTO_INCREMENT PRIMARY KEY,
    permission_code VARCHAR(80) NOT NULL UNIQUE,
    description VARCHAR(255) NOT NULL
) ENGINE=InnoDB;

CREATE TABLE role_permissions (
    role_id INT NOT NULL,
    permission_id INT NOT NULL,
    PRIMARY KEY (role_id, permission_id),
    CONSTRAINT fk_rp_role FOREIGN KEY (role_id) REFERENCES roles(role_id) ON DELETE CASCADE,
    CONSTRAINT fk_rp_perm FOREIGN KEY (permission_id) REFERENCES permissions(permission_id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE users (
    user_id INT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(60) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    full_name VARCHAR(120) NOT NULL,
    email VARCHAR(120) NOT NULL UNIQUE,
    phone VARCHAR(30) NULL,
    department_id INT NULL,
    status ENUM('Active', 'Inactive', 'Locked') NOT NULL DEFAULT 'Active',
    last_login TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_users_username (username),
    INDEX idx_users_status (status)
) ENGINE=InnoDB;

CREATE TABLE user_roles (
    user_id INT NOT NULL,
    role_id INT NOT NULL,
    assigned_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (user_id, role_id),
    CONSTRAINT fk_ur_user FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE,
    CONSTRAINT fk_ur_role FOREIGN KEY (role_id) REFERENCES roles(role_id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- ============================================================================
-- 2. ORGANIZATIONAL STRUCTURE & MASTER DATA
-- ============================================================================

CREATE TABLE categories (
    category_id INT AUTO_INCREMENT PRIMARY KEY,
    category_name VARCHAR(100) NOT NULL UNIQUE,
    description VARCHAR(255) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB;

CREATE TABLE departments (
    department_id INT AUTO_INCREMENT PRIMARY KEY,
    department_name VARCHAR(120) NOT NULL UNIQUE,
    department_code VARCHAR(25) NOT NULL UNIQUE,
    faculty_college VARCHAR(120) NOT NULL,
    head_of_department VARCHAR(120) NOT NULL,
    contact VARCHAR(80) NOT NULL,
    location VARCHAR(150) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_dept_code (department_code)
) ENGINE=InnoDB;

ALTER TABLE users
    ADD CONSTRAINT fk_users_dept FOREIGN KEY (department_id) REFERENCES departments(department_id) ON DELETE SET NULL;

CREATE TABLE locations (
    location_id INT AUTO_INCREMENT PRIMARY KEY,
    building_name VARCHAR(100) NOT NULL,
    room_number VARCHAR(50) NOT NULL,
    campus_zone VARCHAR(80) NOT NULL DEFAULT 'Main Campus',
    description VARCHAR(255) NULL,
    UNIQUE KEY uk_building_room (building_name, room_number)
) ENGINE=InnoDB;

CREATE TABLE employees (
    employee_id INT AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(120) NOT NULL,
    gender ENUM('Male', 'Female', 'Other') NOT NULL,
    phone VARCHAR(30) NOT NULL,
    email VARCHAR(120) NOT NULL UNIQUE,
    position VARCHAR(100) NOT NULL,
    department_id INT NOT NULL,
    employee_type ENUM('Academic', 'Administrative', 'Technical', 'Support') NOT NULL DEFAULT 'Academic',
    status ENUM('Active', 'On Leave', 'Inactive') NOT NULL DEFAULT 'Active',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_emp_dept FOREIGN KEY (department_id) REFERENCES departments(department_id) ON DELETE RESTRICT,
    INDEX idx_emp_dept (department_id),
    INDEX idx_emp_status (status)
) ENGINE=InnoDB;

CREATE TABLE suppliers (
    supplier_id INT AUTO_INCREMENT PRIMARY KEY,
    company_name VARCHAR(150) NOT NULL UNIQUE,
    contact_person VARCHAR(120) NOT NULL,
    phone VARCHAR(30) NOT NULL,
    email VARCHAR(120) NOT NULL,
    address VARCHAR(255) NOT NULL,
    tin VARCHAR(40) NOT NULL UNIQUE,
    status ENUM('Active', 'Inactive', 'Blacklisted') NOT NULL DEFAULT 'Active',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_supplier_status (status)
) ENGINE=InnoDB;

-- ============================================================================
-- 3. CORE INVENTORY ITEMS
-- ============================================================================

CREATE TABLE items (
    item_id INT AUTO_INCREMENT PRIMARY KEY,
    item_code VARCHAR(40) NOT NULL UNIQUE,
    item_name VARCHAR(150) NOT NULL,
    category_id INT NOT NULL,
    description TEXT NULL,
    quantity INT NOT NULL DEFAULT 0 CHECK (quantity >= 0),
    unit VARCHAR(30) NOT NULL DEFAULT 'Piece',
    unit_price DECIMAL(14, 2) NOT NULL DEFAULT 0.00 CHECK (unit_price >= 0),
    total_value DECIMAL(16, 2) GENERATED ALWAYS AS (quantity * unit_price) STORED,
    min_stock_level INT NOT NULL DEFAULT 5 CHECK (min_stock_level >= 0),
    max_stock_level INT NOT NULL DEFAULT 100 CHECK (max_stock_level >= 0),
    location_id INT NULL,
    location_text VARCHAR(150) NOT NULL,
    department_id INT NOT NULL,
    supplier_id INT NULL,
    item_condition ENUM('New', 'Good', 'Fair', 'Damaged', 'Lost') NOT NULL DEFAULT 'New',
    status ENUM('Available', 'Low Stock', 'Out of Stock', 'Issued', 'Damaged') NOT NULL DEFAULT 'Available',
    date_added DATE NOT NULL,
    last_updated TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_item_cat FOREIGN KEY (category_id) REFERENCES categories(category_id) ON DELETE RESTRICT,
    CONSTRAINT fk_item_dept FOREIGN KEY (department_id) REFERENCES departments(department_id) ON DELETE RESTRICT,
    CONSTRAINT fk_item_supp FOREIGN KEY (supplier_id) REFERENCES suppliers(supplier_id) ON DELETE SET NULL,
    CONSTRAINT fk_item_loc FOREIGN KEY (location_id) REFERENCES locations(location_id) ON DELETE SET NULL,
    INDEX idx_item_code (item_code),
    INDEX idx_item_name (item_name),
    INDEX idx_item_status (status),
    INDEX idx_item_dept (department_id),
    INDEX idx_item_cat (category_id)
) ENGINE=InnoDB;

-- ============================================================================
-- 4. PURCHASING & STOCK MOVEMENT TABLES
-- ============================================================================

CREATE TABLE purchases (
    purchase_id INT AUTO_INCREMENT PRIMARY KEY,
    supplier_id INT NOT NULL,
    purchase_date DATE NOT NULL,
    invoice_number VARCHAR(60) NOT NULL UNIQUE,
    total_amount DECIMAL(16, 2) NOT NULL DEFAULT 0.00 CHECK (total_amount >= 0),
    payment_status ENUM('Paid', 'Pending', 'Partial') NOT NULL DEFAULT 'Pending',
    received_by INT NOT NULL,
    notes VARCHAR(255) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_pur_supplier FOREIGN KEY (supplier_id) REFERENCES suppliers(supplier_id) ON DELETE RESTRICT,
    CONSTRAINT fk_pur_receiver FOREIGN KEY (received_by) REFERENCES users(user_id) ON DELETE RESTRICT,
    INDEX idx_pur_date (purchase_date),
    INDEX idx_pur_invoice (invoice_number)
) ENGINE=InnoDB;

CREATE TABLE purchase_items (
    purchase_item_id INT AUTO_INCREMENT PRIMARY KEY,
    purchase_id INT NOT NULL,
    item_id INT NOT NULL,
    quantity INT NOT NULL CHECK (quantity > 0),
    unit_price DECIMAL(14, 2) NOT NULL CHECK (unit_price >= 0),
    line_total DECIMAL(16, 2) GENERATED ALWAYS AS (quantity * unit_price) STORED,
    CONSTRAINT fk_pi_purchase FOREIGN KEY (purchase_id) REFERENCES purchases(purchase_id) ON DELETE CASCADE,
    CONSTRAINT fk_pi_item FOREIGN KEY (item_id) REFERENCES items(item_id) ON DELETE RESTRICT
) ENGINE=InnoDB;

CREATE TABLE stock_transactions (
    transaction_id INT AUTO_INCREMENT PRIMARY KEY,
    item_id INT NOT NULL,
    transaction_type ENUM('STOCK_IN', 'STOCK_OUT', 'ISSUE', 'RETURN', 'DAMAGE', 'ADJUSTMENT') NOT NULL,
    quantity INT NOT NULL CHECK (quantity > 0),
    reference_number VARCHAR(60) NOT NULL,
    transaction_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    performed_by INT NOT NULL,
    notes VARCHAR(255) NULL,
    CONSTRAINT fk_st_item FOREIGN KEY (item_id) REFERENCES items(item_id) ON DELETE RESTRICT,
    CONSTRAINT fk_st_user FOREIGN KEY (performed_by) REFERENCES users(user_id) ON DELETE RESTRICT,
    INDEX idx_st_date (transaction_date),
    INDEX idx_st_type (transaction_type),
    INDEX idx_st_item (item_id)
) ENGINE=InnoDB;

CREATE TABLE stock_in (
    stock_in_id INT AUTO_INCREMENT PRIMARY KEY,
    transaction_id INT NOT NULL UNIQUE,
    item_id INT NOT NULL,
    quantity INT NOT NULL CHECK (quantity > 0),
    supplier_id INT NULL,
    reference_number VARCHAR(60) NOT NULL,
    stock_in_date DATE NOT NULL,
    received_by VARCHAR(120) NOT NULL,
    notes VARCHAR(255) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_si_tx FOREIGN KEY (transaction_id) REFERENCES stock_transactions(transaction_id) ON DELETE CASCADE,
    CONSTRAINT fk_si_item FOREIGN KEY (item_id) REFERENCES items(item_id) ON DELETE RESTRICT,
    CONSTRAINT fk_si_supp FOREIGN KEY (supplier_id) REFERENCES suppliers(supplier_id) ON DELETE SET NULL,
    INDEX idx_si_date (stock_in_date)
) ENGINE=InnoDB;

CREATE TABLE stock_out (
    stock_out_id INT AUTO_INCREMENT PRIMARY KEY,
    transaction_id INT NOT NULL UNIQUE,
    item_id INT NOT NULL,
    quantity INT NOT NULL CHECK (quantity > 0),
    department_id INT NOT NULL,
    requested_by VARCHAR(120) NOT NULL,
    approved_by VARCHAR(120) NOT NULL,
    stock_out_date DATE NOT NULL,
    purpose VARCHAR(200) NOT NULL,
    notes VARCHAR(255) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_so_tx FOREIGN KEY (transaction_id) REFERENCES stock_transactions(transaction_id) ON DELETE CASCADE,
    CONSTRAINT fk_so_item FOREIGN KEY (item_id) REFERENCES items(item_id) ON DELETE RESTRICT,
    CONSTRAINT fk_so_dept FOREIGN KEY (department_id) REFERENCES departments(department_id) ON DELETE RESTRICT,
    INDEX idx_so_date (stock_out_date)
) ENGINE=InnoDB;

-- ============================================================================
-- 5. ASSET ISSUANCE, RETURNS, DAMAGE & REQUESTS
-- ============================================================================

CREATE TABLE issued_items (
    issue_id INT AUTO_INCREMENT PRIMARY KEY,
    item_id INT NOT NULL,
    employee_id INT NOT NULL,
    department_id INT NOT NULL,
    quantity INT NOT NULL CHECK (quantity > 0),
    issue_date DATE NOT NULL,
    expected_return_date DATE NULL,
    issued_by INT NOT NULL,
    status ENUM('Active', 'Returned', 'Overdue') NOT NULL DEFAULT 'Active',
    notes VARCHAR(255) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_issue_item FOREIGN KEY (item_id) REFERENCES items(item_id) ON DELETE RESTRICT,
    CONSTRAINT fk_issue_emp FOREIGN KEY (employee_id) REFERENCES employees(employee_id) ON DELETE RESTRICT,
    CONSTRAINT fk_issue_dept FOREIGN KEY (department_id) REFERENCES departments(department_id) ON DELETE RESTRICT,
    CONSTRAINT fk_issue_user FOREIGN KEY (issued_by) REFERENCES users(user_id) ON DELETE RESTRICT,
    INDEX idx_issue_status (status),
    INDEX idx_issue_date (issue_date)
) ENGINE=InnoDB;

CREATE TABLE returned_items (
    return_id INT AUTO_INCREMENT PRIMARY KEY,
    issue_id INT NOT NULL,
    item_id INT NOT NULL,
    returned_by INT NOT NULL,
    return_date DATE NOT NULL,
    condition_before ENUM('New', 'Good', 'Fair', 'Damaged', 'Lost') NOT NULL,
    condition_after ENUM('New', 'Good', 'Fair', 'Damaged', 'Lost') NOT NULL,
    remarks VARCHAR(255) NULL,
    recorded_by INT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_ret_issue FOREIGN KEY (issue_id) REFERENCES issued_items(issue_id) ON DELETE RESTRICT,
    CONSTRAINT fk_ret_item FOREIGN KEY (item_id) REFERENCES items(item_id) ON DELETE RESTRICT,
    CONSTRAINT fk_ret_emp FOREIGN KEY (returned_by) REFERENCES employees(employee_id) ON DELETE RESTRICT,
    CONSTRAINT fk_ret_user FOREIGN KEY (recorded_by) REFERENCES users(user_id) ON DELETE RESTRICT,
    INDEX idx_ret_date (return_date)
) ENGINE=InnoDB;

CREATE TABLE damaged_items (
    damage_id INT AUTO_INCREMENT PRIMARY KEY,
    item_id INT NOT NULL,
    quantity INT NOT NULL CHECK (quantity > 0),
    damage_type ENUM('Physical', 'Electrical', 'Water', 'Wear & Tear', 'Accidental', 'Obsolete') NOT NULL,
    description TEXT NOT NULL,
    reported_by VARCHAR(120) NOT NULL,
    damage_date DATE NOT NULL,
    estimated_loss DECIMAL(14, 2) NOT NULL DEFAULT 0.00 CHECK (estimated_loss >= 0),
    action_taken ENUM('Under Repair', 'Write-Off', 'Replaced', 'Pending Review') NOT NULL DEFAULT 'Pending Review',
    recorded_by INT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_dmg_item FOREIGN KEY (item_id) REFERENCES items(item_id) ON DELETE RESTRICT,
    CONSTRAINT fk_dmg_user FOREIGN KEY (recorded_by) REFERENCES users(user_id) ON DELETE RESTRICT,
    INDEX idx_dmg_date (damage_date)
) ENGINE=InnoDB;

CREATE TABLE inventory_requests (
    request_id INT AUTO_INCREMENT PRIMARY KEY,
    requester_id INT NOT NULL,
    department_id INT NOT NULL,
    purpose VARCHAR(255) NOT NULL,
    request_date DATE NOT NULL,
    approval_status ENUM('Pending', 'Approved', 'Rejected', 'Completed') NOT NULL DEFAULT 'Pending',
    approved_by INT NULL,
    approval_date DATE NULL,
    remarks VARCHAR(255) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_req_user FOREIGN KEY (requester_id) REFERENCES users(user_id) ON DELETE RESTRICT,
    CONSTRAINT fk_req_dept FOREIGN KEY (department_id) REFERENCES departments(department_id) ON DELETE RESTRICT,
    CONSTRAINT fk_req_approver FOREIGN KEY (approved_by) REFERENCES users(user_id) ON DELETE SET NULL,
    INDEX idx_req_status (approval_status),
    INDEX idx_req_date (request_date)
) ENGINE=InnoDB;

CREATE TABLE request_items (
    request_item_id INT AUTO_INCREMENT PRIMARY KEY,
    request_id INT NOT NULL,
    item_id INT NOT NULL,
    quantity INT NOT NULL CHECK (quantity > 0),
    CONSTRAINT fk_ri_request FOREIGN KEY (request_id) REFERENCES inventory_requests(request_id) ON DELETE CASCADE,
    CONSTRAINT fk_ri_item FOREIGN KEY (item_id) REFERENCES items(item_id) ON DELETE RESTRICT
) ENGINE=InnoDB;

-- ============================================================================
-- 6. AUDIT LOGS
-- ============================================================================

CREATE TABLE audit_logs (
    log_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NULL,
    username VARCHAR(60) NOT NULL,
    action VARCHAR(80) NOT NULL,
    entity_type VARCHAR(60) NULL,
    entity_id VARCHAR(60) NULL,
    description TEXT NOT NULL,
    action_date DATE NOT NULL,
    action_time TIME NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_audit_user FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE SET NULL,
    INDEX idx_audit_date (action_date),
    INDEX idx_audit_action (action),
    INDEX idx_audit_user (username)
) ENGINE=InnoDB;

-- ============================================================================
-- 7. SEED DATA (WERABE UNIVERSITY INITIAL DATASET)
-- ============================================================================

INSERT INTO roles (role_name, description) VALUES
('ADMIN', 'Full system administration, user management, and configuration'),
('INVENTORY_MANAGER', 'Manage inventory items, stock movements, purchases, suppliers, and reports'),
('DEPARTMENT_MANAGER', 'Manage department inventory views, submit and approve department requests'),
('STAFF', 'View available university inventory, submit requests, and view assigned items');

INSERT INTO permissions (permission_code, description) VALUES
('INVENTORY_VIEW', 'View inventory items'),
('INVENTORY_WRITE', 'Create, update, and delete inventory items'),
('STOCK_MANAGE', 'Record stock in and stock out movements'),
('PURCHASE_MANAGE', 'Manage university purchases and suppliers'),
('ISSUE_MANAGE', 'Issue and receive returned assets'),
('REQUEST_SUBMIT', 'Submit inventory requests'),
('REQUEST_APPROVE', 'Approve or reject inventory requests'),
('REPORTS_EXPORT', 'View and export PDF/CSV reports'),
('USER_ADMIN', 'Manage users, roles, and system settings');

-- Assign permissions to roles
INSERT INTO role_permissions (role_id, permission_id)
SELECT 1, permission_id FROM permissions;

INSERT INTO role_permissions (role_id, permission_id)
SELECT 2, permission_id FROM permissions WHERE permission_code IN (
    'INVENTORY_VIEW', 'INVENTORY_WRITE', 'STOCK_MANAGE', 'PURCHASE_MANAGE', 'ISSUE_MANAGE', 'REQUEST_APPROVE', 'REPORTS_EXPORT'
);

INSERT INTO role_permissions (role_id, permission_id)
SELECT 3, permission_id FROM permissions WHERE permission_code IN (
    'INVENTORY_VIEW', 'REQUEST_SUBMIT', 'REQUEST_APPROVE', 'REPORTS_EXPORT'
);

INSERT INTO role_permissions (role_id, permission_id)
SELECT 4, permission_id FROM permissions WHERE permission_code IN (
    'INVENTORY_VIEW', 'REQUEST_SUBMIT'
);

INSERT INTO categories (category_name, description) VALUES
('Computers', 'Desktop workstations, laptops, servers, and monitors'),
('Furniture', 'Lecture hall desks, ergonomic chairs, office cabinets, and tables'),
('Laboratory Equipment', 'Microscopes, oscilloscopes, spectrometers, and glassware'),
('Office Supplies', 'Printer toners, paper reams, binders, and desk accessories'),
('Electronics', 'Projectors, smart boards, UPS units, and audio systems'),
('Networking Equipment', 'Switches, routers, Wi-Fi access points, and fiber racks'),
('Books', 'Reference textbooks, journals, and library archival collections'),
('Cleaning Materials', 'Sanitizers, floor scrubbers, and campus custodial supplies'),
('Stationery', 'Pens, markers, notebooks, and examination booklets'),
('Vehicles', 'University shuttle buses, utility pickups, and service vehicles');

INSERT INTO departments (department_name, department_code, faculty_college, head_of_department, contact, location) VALUES
('Computer Science', 'CS-01', 'College of Computing & Informatics', 'Dr. Kedir Jemal', '+251-46-775-0102', 'Block B, 2nd Floor'),
('Electrical Engineering', 'EE-02', 'College of Engineering & Technology', 'Eng. Samuel Tadesse', '+251-46-775-0145', 'Engineering Complex, Room 108'),
('Biology & Biotechnology', 'BIO-03', 'College of Natural & Computational Sciences', 'Dr. Fatuma Mohammed', '+251-46-775-0211', 'Science Hall, Wing A'),
('Finance & Procurement', 'FIN-04', 'Central Administration', 'Ato Nasir Ahmed', '+251-46-775-0018', 'Admin Building, Ground Floor'),
('University Library', 'LIB-05', 'Academic Support Directorate', 'W/ro Tigist Alemu', '+251-46-775-0301', 'Central Library Building'),
('Campus Facilities & Fleet', 'FAC-06', 'General Services Directorate', 'Ato Bekele Girma', '+251-46-775-0400', 'Facilities Compound');

INSERT INTO locations (building_name, room_number, campus_zone, description) VALUES
('Central Store A', 'Warehouse-01', 'Main Campus', 'Primary university receiving and bulk storage warehouse'),
('Block B', 'Lab-204', 'Main Campus', 'Computer Science high-performance computing lab'),
('Engineering Complex', 'Lab-102', 'Technology Campus', 'Electronics and instrumentation laboratory'),
('Science Hall', 'Lab-115', 'Main Campus', 'Microbiology & wet chemistry laboratory'),
('Admin Building', 'Store-04', 'Main Campus', 'Administrative supplies & stationery room'),
('Central Library', 'Hall-01', 'Main Campus', 'Reading hall and digital archive');

INSERT INTO employees (full_name, gender, phone, email, position, department_id, employee_type, status) VALUES
('Dr. Kedir Jemal', 'Male', '+251-911-234561', 'kedir.jemal@wru.edu.et', 'Department Head & Associate Professor', 1, 'Academic', 'Active'),
('Abebe Bikila', 'Male', '+251-911-345672', 'abebe.bikila@wru.edu.et', 'Senior Lab Technician', 1, 'Technical', 'Active'),
('Eng. Samuel Tadesse', 'Male', '+251-912-456783', 'samuel.tadesse@wru.edu.et', 'Department Head', 2, 'Academic', 'Active'),
('Dr. Fatuma Mohammed', 'Female', '+251-913-567894', 'fatuma.mohammed@wru.edu.et', 'Head of Biology', 3, 'Academic', 'Active'),
('Mekdes Hailu', 'Female', '+251-914-678905', 'mekdes.hailu@wru.edu.et', 'Property & Store Officer', 4, 'Administrative', 'Active'),
('Tigist Alemu', 'Female', '+251-915-789016', 'tigist.alemu@wru.edu.et', 'Chief Librarian', 5, 'Administrative', 'Active'),
('Bekele Girma', 'Male', '+251-916-890127', 'bekele.girma@wru.edu.et', 'Fleet & Facilities Supervisor', 6, 'Technical', 'Active');

INSERT INTO suppliers (company_name, contact_person, phone, email, address, tin, status) VALUES
('EthioTech Systems PLC', 'Dawit Mekonnen', '+251-11-550-2211', 'sales@ethiotech.et', 'Bole Sub-City, Addis Ababa', '0048192031', 'Active'),
('Siltie Academic Furniture & Woodworks', 'Hassen Adem', '+251-46-771-1188', 'orders@siltiefurniture.et', 'Werabe Industrial Zone', '0091283745', 'Active'),
('Addis Scientific Instruments Ltd.', 'Selamawit Bekele', '+251-11-662-4490', 'info@addisscientific.et', 'Kazanchis, Addis Ababa', '0037182910', 'Active'),
('Rift Valley Stationery & Office Mart', 'Yonas Tesfaye', '+251-46-220-8833', 'supply@riftvalleymart.et', 'Hawassa Main Road', '0072918273', 'Active'),
('NetLink Enterprise Solutions', 'Robel Girma', '+251-11-440-7721', 'enterprise@netlink.et', 'Kirkos, Addis Ababa', '0058192734', 'Active');

-- Seed initial users (BCrypt hashes for default passwords documented in README.md; never hardcoded in Java code)
-- Hash corresponds to "Werabe@2026" generated with BCrypt cost 10
INSERT INTO users (username, password_hash, full_name, email, phone, department_id, status) VALUES
('admin', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'System Administrator', 'admin@wru.edu.et', '+251-46-775-0001', 4, 'Active'),
('inv_manager', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'Mekdes Hailu', 'mekdes.hailu@wru.edu.et', '+251-914-678905', 4, 'Active'),
('dept_cs', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'Dr. Kedir Jemal', 'kedir.jemal@wru.edu.et', '+251-911-234561', 1, 'Active'),
('staff_lab', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'Abebe Bikila', 'abebe.bikila@wru.edu.et', '+251-911-345672', 1, 'Active');

INSERT INTO user_roles (user_id, role_id) VALUES
(1, 1),
(2, 2),
(3, 3),
(4, 4);

INSERT INTO items (item_code, item_name, category_id, description, quantity, unit, unit_price, min_stock_level, max_stock_level, location_id, location_text, department_id, supplier_id, item_condition, status, date_added) VALUES
('WRU-CMP-001', 'Dell OptiPlex 7010 Workstation', 1, 'Intel Core i7, 16GB RAM, 512GB NVMe SSD, 24-inch FHD monitor', 42, 'Unit', 68500.00, 10, 80, 2, 'Block B, Lab-204', 1, 1, 'New', 'Available', '2026-09-10'),
('WRU-NET-002', 'Cisco Catalyst 2960-X 48-Port Switch', 6, 'Managed Gigabit Ethernet switch with PoE+ support', 8, 'Unit', 94000.00, 5, 20, 2, 'Block B, Server Rack', 1, 5, 'Good', 'Available', '2026-09-12'),
('WRU-LAB-003', 'Olympus CX23 Binocular Microscope', 3, 'LED illumination biological microscope 40x-1000x', 4, 'Unit', 52000.00, 6, 25, 4, 'Science Hall, Lab-115', 3, 3, 'Good', 'Low Stock', '2026-09-15'),
('WRU-ELC-004', 'Epson EB-X51 XGA Projector', 5, '3800 lumens 3LCD lecture hall multimedia projector', 15, 'Unit', 38500.00, 5, 30, 1, 'Central Store A', 1, 1, 'New', 'Available', '2026-09-18'),
('WRU-FUR-005', 'Ergonomic Lecture Hall Desk & Chair Set', 2, 'Steel-frame laminated student desk with cushioned chair', 120, 'Set', 7800.00, 25, 250, 1, 'Central Store A', 6, 2, 'New', 'Available', '2026-09-20'),
('WRU-OFF-006', 'HP 89A Black LaserJet Toner Cartridge', 4, 'Original high-yield toner cartridge for Enterprise M507', 0, 'Box', 9200.00, 8, 40, 5, 'Admin Building, Store-04', 4, 4, 'New', 'Out of Stock', '2026-09-22'),
('WRU-ELC-007', 'Tektronix TBS1052C Digital Oscilloscope', 3, '50 MHz, 2-channel digital storage oscilloscope', 11, 'Unit', 64000.00, 4, 20, 3, 'Engineering Complex, Lab-102', 2, 3, 'Good', 'Available', '2026-09-25'),
('WRU-STN-008', 'A4 Copy Paper 80gsm (500 Sheets/Ream)', 9, 'Standard university examination & office copy paper', 18, 'Ream', 620.00, 30, 300, 5, 'Admin Building, Store-04', 4, 4, 'New', 'Low Stock', '2026-10-02'),
('WRU-BOK-009', 'Introduction to Algorithms (4th Ed.)', 7, 'Hardcover core CS reference textbooks for library reserve', 35, 'Copy', 3400.00, 10, 60, 6, 'Central Library, Hall-01', 5, 4, 'New', 'Available', '2026-10-05'),
('WRU-VEH-010', 'Toyota HiAce Campus Shuttle Van', 10, '14-seater faculty & academic transport vehicle', 2, 'Vehicle', 4250000.00, 1, 4, 1, 'Facilities Compound Bay 2', 6, 1, 'Good', 'Available', '2026-10-10');

INSERT INTO purchases (supplier_id, purchase_date, invoice_number, total_amount, payment_status, received_by, notes) VALUES
(1, '2026-10-15', 'INV-WRU-2026-001', 1370000.00, 'Paid', 2, 'Q4 Computer Science Lab Expansion'),
(3, '2026-10-20', 'INV-WRU-2026-002', 320000.00, 'Paid', 2, 'Engineering Oscilloscope Batch'),
(4, '2026-11-02', 'INV-WRU-2026-003', 18600.00, 'Pending', 2, 'Monthly A4 Paper Replenishment');

INSERT INTO purchase_items (purchase_id, item_id, quantity, unit_price) VALUES
(1, 1, 20, 68500.00),
(2, 7, 5, 64000.00),
(3, 8, 30, 620.00);

INSERT INTO stock_transactions (item_id, transaction_type, quantity, reference_number, transaction_date, performed_by, notes) VALUES
(1, 'STOCK_IN', 20, 'INV-WRU-2026-001', '2026-10-15 10:30:00', 2, 'Received Dell workstations for Block B Lab-204'),
(7, 'STOCK_IN', 5, 'INV-WRU-2026-002', '2026-10-20 14:15:00', 2, 'Received Tektronix oscilloscopes'),
(8, 'STOCK_OUT', 12, 'REQ-OUT-2026-011', '2026-11-08 09:20:00', 2, 'Issued copy paper to Registrar office');

INSERT INTO stock_in (transaction_id, item_id, quantity, supplier_id, reference_number, stock_in_date, received_by, notes) VALUES
(1, 1, 20, 1, 'INV-WRU-2026-001', '2026-10-15', 'Mekdes Hailu', 'Verified serial numbers against packing list'),
(2, 7, 5, 3, 'INV-WRU-2026-002', '2026-10-20', 'Mekdes Hailu', 'Calibrated and tagged');

INSERT INTO stock_out (transaction_id, item_id, quantity, department_id, requested_by, approved_by, stock_out_date, purpose, notes) VALUES
(3, 8, 12, 4, 'Ato Nasir Ahmed', 'Mekdes Hailu', '2026-11-08', 'Mid-term examination printing', 'Delivered to Finance & Registrar');

INSERT INTO issued_items (item_id, employee_id, department_id, quantity, issue_date, expected_return_date, issued_by, status, notes) VALUES
(4, 1, 1, 2, '2026-10-25', '2026-12-20', 2, 'Active', 'Assigned for CS Seminar Rooms 1 & 2'),
(3, 4, 3, 2, '2026-10-01', '2026-11-15', 2, 'Overdue', 'Biology Field Research Kit'),
(1, 2, 1, 1, '2026-09-28', '2026-10-28', 2, 'Returned', 'Temporary instructor workstation');

INSERT INTO returned_items (issue_id, item_id, returned_by, return_date, condition_before, condition_after, remarks, recorded_by) VALUES
(3, 1, 2, '2026-10-27', 'Good', 'Good', 'Returned on time with power adapter and HDMI cable', 2);

INSERT INTO damaged_items (item_id, quantity, damage_type, description, reported_by, damage_date, estimated_loss, action_taken, recorded_by) VALUES
(4, 1, 'Electrical', 'Lamp ballast failure during campus voltage surge in Hall 3', 'Abebe Bikila', '2026-11-05', 14500.00, 'Under Repair', 2);

INSERT INTO inventory_requests (requester_id, department_id, purpose, request_date, approval_status, approved_by, approval_date, remarks) VALUES
(3, 1, 'Additional network switches for Cybersecurity Lab', '2026-11-18', 'Pending', NULL, NULL, 'Needed before semester project week'),
(4, 1, 'Replacement toner cartridges for CS Department office', '2026-11-12', 'Approved', 2, '2026-11-13', 'Approved pending supplier restock');

INSERT INTO request_items (request_id, item_id, quantity) VALUES
(1, 2, 2),
(2, 6, 3);

INSERT INTO audit_logs (user_id, username, action, entity_type, entity_id, description, action_date, action_time) VALUES
(1, 'admin', 'LOGIN', 'User', '1', 'Administrator signed into Werabe University Inventory System', '2026-11-28', '08:30:00'),
(2, 'inv_manager', 'STOCK_IN', 'Item', '1', 'Recorded Stock In (+20) for Dell OptiPlex 7010 Workstation', '2026-10-15', '10:30:00'),
(2, 'inv_manager', 'ISSUE_ITEM', 'IssuedItem', '1', 'Issued 2x Epson EB-X51 Projector to Dr. Kedir Jemal', '2026-10-25', '11:15:00'),
(2, 'inv_manager', 'APPROVE_REQUEST', 'InventoryRequest', '2', 'Approved request #2 from Computer Science department', '2026-11-13', '09:45:00');
