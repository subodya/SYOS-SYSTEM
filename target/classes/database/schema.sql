-- ============================================================================
-- src/main/resources/database/schema.sql
-- SYOS Database Schema Creation Script
-- Creates all tables with proper constraints, indexes, and relationships
-- ============================================================================

-- Use the SYOS database
USE syos_db;

-- Set storage engine and character set
SET default_storage_engine=InnoDB;
SET names utf8mb4;

-- Drop existing tables in correct order (foreign key dependencies)
DROP TABLE IF EXISTS audit_log;
DROP TABLE IF EXISTS bill_items;
DROP TABLE IF EXISTS bills;
DROP TABLE IF EXISTS customers;
DROP TABLE IF EXISTS store_inventory;
DROP TABLE IF EXISTS items;
DROP TABLE IF EXISTS categories;

-- ============================================================================
-- Categories Table - Hierarchical category system
-- ============================================================================
CREATE TABLE categories (
    category_code VARCHAR(3) NOT NULL PRIMARY KEY,
    category_name VARCHAR(50) NOT NULL,
    parent_category VARCHAR(3) NULL,
    description TEXT NULL,
    created_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    
    -- Indexes
    INDEX idx_parent_category (parent_category),
    INDEX idx_category_name (category_name),
    
    -- Constraints
    FOREIGN KEY (parent_category) REFERENCES categories(category_code) 
        ON DELETE SET NULL ON UPDATE CASCADE,
    
    CONSTRAINT chk_category_code_format CHECK (
        category_code REGEXP '^[A-Z]{3}$'
    ),
    CONSTRAINT chk_category_name_not_empty CHECK (
        TRIM(category_name) != ''
    )
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
COMMENT='Product categories with hierarchical structure';

-- ============================================================================
-- Items Table - Product master data
-- ============================================================================
CREATE TABLE items (
    item_code VARCHAR(20) NOT NULL PRIMARY KEY,
    item_name VARCHAR(100) NOT NULL,
    category_code VARCHAR(3) NOT NULL,
    base_price DECIMAL(10,2) NOT NULL,
    reorder_level INT NOT NULL DEFAULT 50,
    unit_type VARCHAR(10) NOT NULL,
    attributes JSON NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    
    -- Indexes
    INDEX idx_category_code (category_code),
    INDEX idx_item_name (item_name),
    INDEX idx_is_active (is_active),
    INDEX idx_base_price (base_price),
    INDEX idx_reorder_level (reorder_level),
    
    -- Full-text search index for item names
    FULLTEXT INDEX ft_item_name (item_name),
    
    -- Constraints
    FOREIGN KEY (category_code) REFERENCES categories(category_code) 
        ON DELETE RESTRICT ON UPDATE CASCADE,
    
    CONSTRAINT chk_item_code_format CHECK (
        item_code REGEXP '^[A-Z]{3}-[A-Z]{3}-[0-9]{4}(-[A-Z0-9]{1,10})?$'
    ),
    CONSTRAINT chk_base_price_positive CHECK (base_price >= 0),
    CONSTRAINT chk_reorder_level_positive CHECK (reorder_level >= 0),
    CONSTRAINT chk_item_name_not_empty CHECK (TRIM(item_name) != ''),
    CONSTRAINT chk_unit_type_not_empty CHECK (TRIM(unit_type) != '')
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
COMMENT='Product master data with hierarchical item codes';

-- ============================================================================
-- Store Inventory Table - Batch-wise inventory tracking
-- ============================================================================
CREATE TABLE store_inventory (
    batch_id INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    item_code VARCHAR(20) NOT NULL,
    purchase_date DATE NOT NULL,
    expiry_date DATE NULL,
    quantity INT NOT NULL,
    cost_price DECIMAL(10,2) NOT NULL,
    status ENUM('STORE', 'SHELF_POS', 'SHELF_WEB', 'SOLD', 'EXPIRED') NOT NULL DEFAULT 'STORE',
    created_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    
    -- Indexes for optimal query performance
    INDEX idx_item_code (item_code),
    INDEX idx_status (status),
    INDEX idx_purchase_date (purchase_date),
    INDEX idx_expiry_date (expiry_date),
    INDEX idx_quantity (quantity),
    INDEX idx_item_status (item_code, status),
    INDEX idx_expiry_status (expiry_date, status),
    
    -- Composite index for FIFO with expiry priority
    INDEX idx_fifo_expiry (item_code, status, expiry_date, purchase_date),
    
    -- Constraints
    FOREIGN KEY (item_code) REFERENCES items(item_code) 
        ON DELETE RESTRICT ON UPDATE CASCADE,
    
    CONSTRAINT chk_quantity_non_negative CHECK (quantity >= 0),
    CONSTRAINT chk_cost_price_non_negative CHECK (cost_price >= 0),
    CONSTRAINT chk_expiry_after_purchase CHECK (
        expiry_date IS NULL OR expiry_date > purchase_date
    ),
    CONSTRAINT chk_purchase_date_not_future CHECK (
        purchase_date <= CURDATE()
    )
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
COMMENT='Batch-wise inventory tracking with FIFO and expiry management';

-- ============================================================================
-- Customers Table - Web customer management
-- ============================================================================
CREATE TABLE customers (
    customer_id INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    email VARCHAR(100) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    registration_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    last_login TIMESTAMP NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    
    -- Indexes
    INDEX idx_username (username),
    INDEX idx_email (email),
    INDEX idx_is_active (is_active),
    INDEX idx_registration_date (registration_date),
    INDEX idx_last_login (last_login),
    
    -- Constraints
    CONSTRAINT chk_username_format CHECK (
        username REGEXP '^[a-zA-Z0-9_]{3,50}$'
    ),
    CONSTRAINT chk_email_format CHECK (
        email REGEXP '^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$'
    ),
    CONSTRAINT chk_username_not_empty CHECK (TRIM(username) != ''),
    CONSTRAINT chk_email_not_empty CHECK (TRIM(email) != ''),
    CONSTRAINT chk_password_hash_not_empty CHECK (TRIM(password_hash) != '')
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
COMMENT='Customer information for web transactions';

-- ============================================================================
-- Bills Table - Transaction headers
-- ============================================================================
CREATE TABLE bills (
    bill_id INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    bill_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    transaction_type ENUM('POS', 'WEB') NOT NULL,
    total_amount DECIMAL(10,2) NOT NULL,
    discount_amount DECIMAL(10,2) NOT NULL DEFAULT 0,
    cash_tendered DECIMAL(10,2) NOT NULL,
    change_amount DECIMAL(10,2) NOT NULL,
    customer_id INT NULL,
    is_voided BOOLEAN NOT NULL DEFAULT FALSE,
    created_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    
    -- Indexes
    INDEX idx_bill_date (bill_date),
    INDEX idx_transaction_type (transaction_type),
    INDEX idx_customer_id (customer_id),
    INDEX idx_is_voided (is_voided),
    INDEX idx_total_amount (total_amount),
    
    -- Composite indexes for common queries
    INDEX idx_date_type (bill_date, transaction_type),
    INDEX idx_date_voided (bill_date, is_voided),
    
    -- Constraints
    FOREIGN KEY (customer_id) REFERENCES customers(customer_id) 
        ON DELETE SET NULL ON UPDATE CASCADE,
    
    CONSTRAINT chk_total_amount_non_negative CHECK (total_amount >= 0),
    CONSTRAINT chk_discount_amount_non_negative CHECK (discount_amount >= 0),
    CONSTRAINT chk_cash_tendered_non_negative CHECK (cash_tendered >= 0),
    CONSTRAINT chk_change_amount_non_negative CHECK (change_amount >= 0),
    CONSTRAINT chk_discount_not_exceed_total CHECK (discount_amount <= total_amount),
    CONSTRAINT chk_change_calculation CHECK (
        change_amount = cash_tendered - (total_amount - discount_amount)
    ),
    CONSTRAINT chk_web_requires_customer CHECK (
        transaction_type != 'WEB' OR customer_id IS NOT NULL
    )
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
COMMENT='Transaction headers with payment details';

-- ============================================================================
-- Bill Items Table - Transaction line items
-- ============================================================================
CREATE TABLE bill_items (
    bill_item_id INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    bill_id INT NOT NULL,
    item_code VARCHAR(20) NOT NULL,
    item_name VARCHAR(100) NOT NULL,
    quantity INT NOT NULL,
    unit_price DECIMAL(10,2) NOT NULL,
    total_price DECIMAL(10,2) NOT NULL,
    created_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    
    -- Indexes
    INDEX idx_bill_id (bill_id),
    INDEX idx_item_code (item_code),
    INDEX idx_item_name (item_name),
    
    -- Constraints
    FOREIGN KEY (bill_id) REFERENCES bills(bill_id) 
        ON DELETE CASCADE ON UPDATE CASCADE,
    FOREIGN KEY (item_code) REFERENCES items(item_code) 
        ON DELETE RESTRICT ON UPDATE CASCADE,
    
    CONSTRAINT chk_quantity_positive CHECK (quantity > 0),
    CONSTRAINT chk_unit_price_non_negative CHECK (unit_price >= 0),
    CONSTRAINT chk_total_price_non_negative CHECK (total_price >= 0),
    CONSTRAINT chk_total_price_calculation CHECK (
        total_price = quantity * unit_price
    ),
    CONSTRAINT chk_item_name_not_empty CHECK (TRIM(item_name) != '')
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
COMMENT='Transaction line items with pricing details';

-- ============================================================================
-- Audit Log Table - System audit trail
-- ============================================================================
CREATE TABLE audit_log (
    log_id INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    table_name VARCHAR(50) NOT NULL,
    operation ENUM('INSERT', 'UPDATE', 'DELETE') NOT NULL,
    record_id VARCHAR(50) NOT NULL,
    old_values JSON NULL,
    new_values JSON NULL,
    changed_by VARCHAR(100) NULL,
    change_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    ip_address VARCHAR(45) NULL,
    user_agent TEXT NULL,
    
    -- Indexes
    INDEX idx_table_name (table_name),
    INDEX idx_operation (operation),
    INDEX idx_record_id (record_id),
    INDEX idx_change_date (change_date),
    INDEX idx_changed_by (changed_by),
    
    -- Composite indexes for common audit queries
    INDEX idx_table_record (table_name, record_id),
    INDEX idx_table_date (table_name, change_date),
    INDEX idx_operation_date (operation, change_date),
    
    -- Constraints
    CONSTRAINT chk_table_name_not_empty CHECK (TRIM(table_name) != ''),
    CONSTRAINT chk_record_id_not_empty CHECK (TRIM(record_id) != '')
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
COMMENT='Audit trail for all data changes';

-- ============================================================================
-- VIEWS FOR REPORTING AND BUSINESS INTELLIGENCE
-- ============================================================================

-- Current Stock Summary View
CREATE VIEW v_current_stock AS
SELECT 
    i.item_code,
    i.item_name,
    i.category_code,
    i.base_price,
    i.reorder_level,
    i.unit_type,
    COALESCE(SUM(CASE WHEN si.status = 'STORE' THEN si.quantity END), 0) AS store_quantity,
    COALESCE(SUM(CASE WHEN si.status = 'SHELF_POS' THEN si.quantity END), 0) AS pos_shelf_quantity,
    COALESCE(SUM(CASE WHEN si.status = 'SHELF_WEB' THEN si.quantity END), 0) AS web_shelf_quantity,
    COALESCE(SUM(CASE WHEN si.status IN ('STORE', 'SHELF_POS', 'SHELF_WEB') THEN si.quantity END), 0) AS total_quantity,
    CASE 
        WHEN COALESCE(SUM(CASE WHEN si.status IN ('STORE', 'SHELF_POS', 'SHELF_WEB') THEN si.quantity END), 0) < i.reorder_level 
        THEN TRUE 
        ELSE FALSE 
    END AS needs_reorder
FROM items i
LEFT JOIN store_inventory si ON i.item_code = si.item_code
WHERE i.is_active = TRUE
GROUP BY i.item_code, i.item_name, i.category_code, i.base_price, i.reorder_level, i.unit_type;

-- Items Expiring Soon View
CREATE VIEW v_items_expiring_soon AS
SELECT 
    si.batch_id,
    si.item_code,
    i.item_name,
    si.purchase_date,
    si.expiry_date,
    si.quantity,
    si.status,
    DATEDIFF(si.expiry_date, CURDATE()) AS days_until_expiry
FROM store_inventory si
JOIN items i ON si.item_code = i.item_code
WHERE si.expiry_date IS NOT NULL
  AND si.expiry_date <= DATE_ADD(CURDATE(), INTERVAL 7 DAY)
  AND si.expiry_date > CURDATE()
  AND si.quantity > 0
  AND si.status IN ('STORE', 'SHELF_POS', 'SHELF_WEB')
ORDER BY si.expiry_date, si.item_code;

-- Daily Sales Summary View
CREATE VIEW v_daily_sales_summary AS
SELECT 
    DATE(b.bill_date) AS sale_date,
    b.transaction_type,
    COUNT(DISTINCT b.bill_id) AS total_bills,
    SUM(b.total_amount) AS total_revenue,
    SUM(b.discount_amount) AS total_discounts,
    AVG(b.total_amount) AS average_bill_amount,
    SUM(bi.quantity) AS total_items_sold
FROM bills b
JOIN bill_items bi ON b.bill_id = bi.bill_id
WHERE b.is_voided = FALSE
GROUP BY DATE(b.bill_date), b.transaction_type
ORDER BY sale_date DESC, transaction_type;

-- ============================================================================
-- STORED PROCEDURES FOR BUSINESS OPERATIONS
-- ============================================================================

DELIMITER //

-- Procedure to get stock levels for an item
CREATE PROCEDURE sp_get_stock_levels(IN p_item_code VARCHAR(20))
BEGIN
    SELECT 
        item_code,
        status,
        SUM(quantity) as total_quantity,
        COUNT(*) as batch_count,
        MIN(expiry_date) as earliest_expiry,
        MAX(expiry_date) as latest_expiry
    FROM store_inventory 
    WHERE item_code = p_item_code 
      AND quantity > 0
    GROUP BY item_code, status
    ORDER BY status;
END //

-- Procedure to find items needing reorder
CREATE PROCEDURE sp_items_needing_reorder()
BEGIN
    SELECT 
        i.item_code,
        i.item_name,
        i.category_code,
        i.reorder_level,
        COALESCE(SUM(CASE WHEN si.status IN ('STORE', 'SHELF_POS', 'SHELF_WEB') THEN si.quantity END), 0) AS current_stock,
        CASE 
            WHEN COALESCE(SUM(CASE WHEN si.status IN ('STORE', 'SHELF_POS', 'SHELF_WEB') THEN si.quantity END), 0) = 0 
            THEN 'CRITICAL'
            WHEN COALESCE(SUM(CASE WHEN si.status IN ('STORE', 'SHELF_POS', 'SHELF_WEB') THEN si.quantity END), 0) < (i.reorder_level * 0.5) 
            THEN 'HIGH'
            WHEN COALESCE(SUM(CASE WHEN si.status IN ('STORE', 'SHELF_POS', 'SHELF_WEB') THEN si.quantity END), 0) < (i.reorder_level * 0.8) 
            THEN 'MEDIUM'
            ELSE 'LOW'
        END AS priority
    FROM items i
    LEFT JOIN store_inventory si ON i.item_code = si.item_code
    WHERE i.is_active = TRUE
    GROUP BY i.item_code, i.item_name, i.category_code, i.reorder_level
    HAVING current_stock < i.reorder_level
    ORDER BY 
        CASE 
            WHEN current_stock = 0 THEN 1
            WHEN current_stock < (i.reorder_level * 0.5) THEN 2
            WHEN current_stock < (i.reorder_level * 0.8) THEN 3
            ELSE 4
        END,
        i.item_code;
END //

DELIMITER ;

-- ============================================================================
-- INDEXES FOR PERFORMANCE OPTIMIZATION
-- ============================================================================

-- Additional indexes for complex queries
CREATE INDEX idx_bills_date_type_amount ON bills(bill_date, transaction_type, total_amount);
CREATE INDEX idx_bill_items_performance ON bill_items(bill_id, item_code, quantity);
CREATE INDEX idx_inventory_item_expiry ON store_inventory(item_code, expiry_date, status);

-- ============================================================================
-- DATABASE CONFIGURATION
-- ============================================================================

-- Set appropriate MySQL settings for the SYOS system
SET GLOBAL innodb_buffer_pool_size = 134217728; -- 128MB
SET GLOBAL max_connections = 100;
SET GLOBAL query_cache_size = 16777216; -- 16MB

-- Enable strict mode for data integrity
SET sql_mode = 'STRICT_TRANS_TABLES,ERROR_FOR_DIVISION_BY_ZERO,NO_AUTO_CREATE_USER,NO_ENGINE_SUBSTITUTION';

-- ============================================================================
-- COMPLETION MESSAGE
-- ============================================================================

-- Display success message
SELECT 'SYOS Database Schema Created Successfully!' as 'Status',
       'All tables, indexes, views, and stored procedures have been created.' as 'Message',
       NOW() as 'Completion_Time';