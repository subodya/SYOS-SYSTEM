package com.syos.infrastructure.persistence;

import com.syos.infrastructure.config.DatabaseConfig;
import java.sql.*;
import java.util.logging.Logger;
import java.util.logging.Level;

/**
 * Database initialization and schema management utility
 * Handles database setup, schema creation, and initial data loading
 */
public class DatabaseInitializer {
    private static final Logger LOGGER = Logger.getLogger(DatabaseInitializer.class.getName());
    private final DatabaseConnection dbConnection;
    private final DatabaseConfig dbConfig;
    
    public DatabaseInitializer() throws SQLException {
        this.dbConnection = DatabaseConnection.getInstance();
        this.dbConfig = DatabaseConfig.getInstance();
    }
    
    /**
     * Initialize complete database with schema and sample data
     */
    public void initializeDatabase() throws SQLException {
        LOGGER.info("Starting database initialization...");
        
        try {
            // Create database if it doesn't exist
            createDatabaseIfNotExists();
            
            // Execute schema creation
            executeSchemaScript();
            
            // Load initial data
            loadInitialData();
            
            // Verify installation
            verifyInstallation();
            
            LOGGER.info("Database initialization completed successfully!");
            
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Database initialization failed", e);
            throw e;
        }
    }
    
    /**
     * Create database if it doesn't exist
     */
    private void createDatabaseIfNotExists() throws SQLException {
        String dbUrl = dbConfig.getDatabaseUrl();
        String dbName = extractDatabaseName(dbUrl);
        
        // Connect to MySQL server without specific database
        String serverUrl = dbUrl.substring(0, dbUrl.lastIndexOf("/")) + "/";
        
        try (Connection conn = DriverManager.getConnection(
                serverUrl, 
                dbConfig.getUsername(), 
                dbConfig.getPassword());
             Statement stmt = conn.createStatement()) {
            
            String createDbSql = "CREATE DATABASE IF NOT EXISTS " + dbName + 
                               " CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci";
            stmt.executeUpdate(createDbSql);
            
            LOGGER.info("Database " + dbName + " created or verified");
            
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Failed to create database: " + dbName, e);
            throw e;
        }
    }
    
    /**
     * Execute schema creation script
     */
    private void executeSchemaScript() throws SQLException {
        LOGGER.info("Executing schema creation script...");
        
        String schemaScript = getSchemaScript();
        executeScript(schemaScript, "Schema creation");
        
        LOGGER.info("Schema creation completed");
    }
    
    /**
     * Load initial data (categories, sample items)
     */
    private void loadInitialData() throws SQLException {
        LOGGER.info("Loading initial data...");
        
        try {
            loadCategories();
            loadSampleItems();
            LOGGER.info("Initial data loading completed");
        } catch (SQLException e) {
            LOGGER.log(Level.WARNING, "Some initial data may not have loaded correctly", e);
            // Continue - this is not critical for system operation
        }
    }
    
    /**
     * Get the complete schema creation script
     */
    private String getSchemaScript() {
        return """
            -- SYOS Database Schema Creation Script
            USE syos_db;
            
            -- Categories Table with proper hierarchy support
            CREATE TABLE IF NOT EXISTS categories (
                category_code VARCHAR(3) PRIMARY KEY,
                category_name VARCHAR(50) NOT NULL,
                parent_category VARCHAR(3),
                description TEXT,
                created_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                INDEX idx_parent (parent_category),
                FOREIGN KEY (parent_category) REFERENCES categories(category_code) ON DELETE SET NULL
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
            
            -- Items Table with enhanced structure
            CREATE TABLE IF NOT EXISTS items (
                item_code VARCHAR(20) PRIMARY KEY,
                item_name VARCHAR(100) NOT NULL,
                category_code VARCHAR(3) NOT NULL,
                base_price DECIMAL(10,2) NOT NULL CHECK (base_price >= 0),
                reorder_level INT DEFAULT 50 CHECK (reorder_level >= 0),
                unit_type VARCHAR(10) NOT NULL,
                attributes JSON,
                is_active BOOLEAN DEFAULT TRUE,
                created_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                updated_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                INDEX idx_category (category_code),
                INDEX idx_active (is_active),
                INDEX idx_item_name (item_name),
                FOREIGN KEY (category_code) REFERENCES categories(category_code) ON DELETE RESTRICT
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
            
            -- Store Inventory Table with improved constraints
            CREATE TABLE IF NOT EXISTS store_inventory (
                batch_id INT AUTO_INCREMENT PRIMARY KEY,
                item_code VARCHAR(20) NOT NULL,
                purchase_date DATE NOT NULL,
                expiry_date DATE NULL,
                quantity INT NOT NULL CHECK (quantity >= 0),
                cost_price DECIMAL(10,2) NOT NULL CHECK (cost_price >= 0),
                status ENUM('STORE', 'SHELF_POS', 'SHELF_WEB', 'SOLD', 'EXPIRED') DEFAULT 'STORE',
                created_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                updated_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                INDEX idx_item_code (item_code),
                INDEX idx_status (status),
                INDEX idx_expiry (expiry_date),
                INDEX idx_purchase (purchase_date),
                INDEX idx_quantity (quantity),
                FOREIGN KEY (item_code) REFERENCES items(item_code) ON DELETE RESTRICT,
                CONSTRAINT chk_expiry_after_purchase CHECK (expiry_date IS NULL OR expiry_date > purchase_date)
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
            
            -- Bills Table with proper constraints
            CREATE TABLE IF NOT EXISTS bills (
                bill_id INT AUTO_INCREMENT PRIMARY KEY,
                bill_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                transaction_type ENUM('POS', 'WEB') NOT NULL,
                total_amount DECIMAL(10,2) NOT NULL CHECK (total_amount >= 0),
                discount_amount DECIMAL(10,2) DEFAULT 0 CHECK (discount_amount >= 0),
                cash_tendered DECIMAL(10,2) NOT NULL CHECK (cash_tendered >= 0),
                change_amount DECIMAL(10,2) NOT NULL CHECK (change_amount >= 0),
                customer_id INT NULL,
                is_voided BOOLEAN DEFAULT FALSE,
                created_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                INDEX idx_bill_date (bill_date),
                INDEX idx_transaction_type (transaction_type),
                INDEX idx_customer (customer_id),
                INDEX idx_voided (is_voided)
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
            
            -- Bill Items Table
            CREATE TABLE IF NOT EXISTS bill_items (
                bill_item_id INT AUTO_INCREMENT PRIMARY KEY,
                bill_id INT NOT NULL,
                item_code VARCHAR(20) NOT NULL,
                item_name VARCHAR(100) NOT NULL,
                quantity INT NOT NULL CHECK (quantity > 0),
                unit_price DECIMAL(10,2) NOT NULL CHECK (unit_price >= 0),
                total_price DECIMAL(10,2) NOT NULL CHECK (total_price >= 0),
                INDEX idx_bill_id (bill_id),
                INDEX idx_item_code (item_code),
                FOREIGN KEY (bill_id) REFERENCES bills(bill_id) ON DELETE CASCADE,
                FOREIGN KEY (item_code) REFERENCES items(item_code) ON DELETE RESTRICT,
                CONSTRAINT chk_total_price CHECK (total_price = quantity * unit_price)
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
            
            -- Customers Table with enhanced security
            CREATE TABLE IF NOT EXISTS customers (
                customer_id INT AUTO_INCREMENT PRIMARY KEY,
                username VARCHAR(50) UNIQUE NOT NULL,
                email VARCHAR(100) UNIQUE NOT NULL,
                password_hash VARCHAR(255) NOT NULL,
                registration_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                last_login TIMESTAMP NULL,
                is_active BOOLEAN DEFAULT TRUE,
                INDEX idx_username (username),
                INDEX idx_email (email),
                INDEX idx_active (is_active)
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
            
            -- Audit Log Table for tracking changes
            CREATE TABLE IF NOT EXISTS audit_log (
                log_id INT AUTO_INCREMENT PRIMARY KEY,
                table_name VARCHAR(50) NOT NULL,
                operation ENUM('INSERT', 'UPDATE', 'DELETE') NOT NULL,
                record_id VARCHAR(20) NOT NULL,
                old_values JSON,
                new_values JSON,
                changed_by VARCHAR(50),
                change_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                INDEX idx_table_operation (table_name, operation),
                INDEX idx_change_date (change_date),
                INDEX idx_record_id (record_id)
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
            """;
    }
    
    /**
     * Load category data
     */
    private void loadCategories() throws SQLException {
        String categoriesData = """
            INSERT IGNORE INTO categories (category_code, category_name, parent_category, description) VALUES 
            ('FOD', 'Food Items', NULL, 'All consumable food products'),
            ('PAP', 'Paper Products', NULL, 'Stationery and paper items'),
            ('CLN', 'Cleaning Products', NULL, 'Household cleaning supplies'),
            ('ELC', 'Electronics', NULL, 'Electronic items and accessories'),
            ('RIC', 'Rice Products', 'FOD', 'All types of rice'),
            ('VEG', 'Vegetables', 'FOD', 'Fresh vegetables'),
            ('FRT', 'Fruits', 'FOD', 'Fresh fruits'),
            ('DAI', 'Dairy Products', 'FOD', 'Dairy and milk products'),
            ('STA', 'Stationery', 'PAP', 'Office and school stationery'),
            ('TIS', 'Tissue Papers', 'PAP', 'Tissue and toilet papers'),
            ('DET', 'Detergents', 'CLN', 'Cleaning detergents'),
            ('DIS', 'Disinfectants', 'CLN', 'Disinfectant products'),
            ('BAT', 'Batteries', 'ELC', 'All types of batteries'),
            ('BLB', 'Light Bulbs', 'ELC', 'Light bulbs and LED lights');
            """;
        
        executeScript(categoriesData, "Categories loading");
        LOGGER.info("Categories loaded successfully");
    }
    
    /**
     * Load sample items for demonstration
     */
    private void loadSampleItems() throws SQLException {
        String itemsData = """
            INSERT IGNORE INTO items (item_code, item_name, category_code, base_price, reorder_level, unit_type, attributes) VALUES 
            ('FOD-RIC-0001-5KG', 'Premium Basmati Rice 5kg', 'RIC', 850.00, 50, 'BAG', '{"weight": "5kg", "brand": "Premium", "origin": "India"}'),
            ('FOD-RIC-0002-10KG', 'Red Rice 10kg', 'RIC', 1200.00, 30, 'BAG', '{"weight": "10kg", "type": "red", "organic": true}'),
            ('FOD-RIC-0003-2KG', 'White Rice 2kg', 'RIC', 420.00, 75, 'BAG', '{"weight": "2kg", "type": "white", "local": true}'),
            ('PAP-STA-0001-A4R500', 'A4 Paper Red 500gsm', 'STA', 25.00, 100, 'SHEET', '{"size": "A4", "color": "red", "weight": "500gsm", "brand": "ColorMax"}'),
            ('PAP-STA-0002-A4W80', 'A4 Paper White 80gsm', 'STA', 15.00, 200, 'SHEET', '{"size": "A4", "color": "white", "weight": "80gsm", "multipurpose": true}'),
            ('CLN-DET-0001-1L', 'Liquid Detergent 1L', 'DET', 380.00, 25, 'BOTTLE', '{"volume": "1L", "type": "liquid", "scent": "lavender"}'),
            ('CLN-DET-0002-500ML', 'Dishwashing Liquid 500ml', 'DET', 220.00, 40, 'BOTTLE', '{"volume": "500ml", "type": "dish_liquid", "antibacterial": true}'),
            ('FOD-VEG-0001-1KG', 'Fresh Tomatoes 1kg', 'VEG', 150.00, 20, 'KG', '{"weight": "1kg", "perishable": true, "organic": false}'),
            ('FOD-DAI-0001-1L', 'Fresh Milk 1L', 'DAI', 200.00, 15, 'BOTTLE', '{"volume": "1L", "fat_content": "3.5%", "pasteurized": true}'),
            ('ELC-BAT-0001-AA4', 'AA Alkaline Batteries 4-pack', 'BAT', 450.00, 40, 'PACK', '{"type": "AA", "technology": "alkaline", "count": 4}'),
            ('PAP-TIS-0001-200S', 'Facial Tissue 200 sheets', 'TIS', 180.00, 60, 'BOX', '{"sheets": 200, "layers": 2, "softness": "premium"}'),
            ('CLN-DIS-0001-250ML', 'Surface Disinfectant 250ml', 'DIS', 320.00, 30, 'BOTTLE', '{"volume": "250ml", "kills_germs": "99.9%", "surface_safe": true}');
            """;
        
        executeScript(itemsData, "Sample items loading");
        LOGGER.info("Sample items loaded successfully");
    }
    
    /**
     * Execute SQL script with proper error handling
     */
    private void executeScript(String script, String operation) throws SQLException {
        try (Connection conn = dbConnection.getConnection();
             Statement stmt = conn.createStatement()) {
            
            // Split script by semicolons and execute each statement
            String[] statements = script.split(";");
            
            for (String sql : statements) {
                sql = sql.trim();
                if (!sql.isEmpty() && !sql.startsWith("--") && !sql.startsWith("/*")) {
                    try {
                        stmt.execute(sql);
                    } catch (SQLException e) {
                        // Log but don't fail on warnings (like table exists, etc.)
                        if (e.getMessage().toLowerCase().contains("already exists") ||
                            e.getMessage().toLowerCase().contains("duplicate")) {
                            LOGGER.fine("Skipping: " + e.getMessage());
                        } else {
                            LOGGER.warning("SQL warning during " + operation + ": " + e.getMessage());
                        }
                    }
                }
            }
            
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Failed to execute " + operation, e);
            throw e;
        }
    }
    
    /**
     * Verify database installation by checking tables and data
     */
    private void verifyInstallation() throws SQLException {
        LOGGER.info("Verifying database installation...");
        
        try (Connection conn = dbConnection.getConnection();
             Statement stmt = conn.createStatement()) {
            
            // Check if all required tables exist
            String[] requiredTables = {
                "categories", "items", "store_inventory", 
                "bills", "bill_items", "customers", "audit_log"
            };
            
            for (String table : requiredTables) {
                ResultSet rs = stmt.executeQuery("SHOW TABLES LIKE '" + table + "'");
                if (!rs.next()) {
                    throw new SQLException("Required table not found: " + table);
                }
                rs.close();
            }
            
            // Check if categories are loaded
            ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM categories");
            if (rs.next() && rs.getInt(1) > 0) {
                LOGGER.info("Categories verified: " + rs.getInt(1) + " entries");
            }
            rs.close();
            
            // Check if sample items are loaded
            rs = stmt.executeQuery("SELECT COUNT(*) FROM items");
            if (rs.next() && rs.getInt(1) > 0) {
                LOGGER.info("Items verified: " + rs.getInt(1) + " entries");
            }
            rs.close();
            
            LOGGER.info("Database installation verification completed successfully");
            
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Database verification failed", e);
            throw e;
        }
    }
    
    /**
     * Extract database name from JDBC URL
     */
    private String extractDatabaseName(String jdbcUrl) {
        // Extract database name from URL like jdbc:mysql://localhost:3306/syos_db?params
        int lastSlash = jdbcUrl.lastIndexOf("/");
        int questionMark = jdbcUrl.indexOf("?", lastSlash);
        
        if (questionMark > 0) {
            return jdbcUrl.substring(lastSlash + 1, questionMark);
        } else {
            return jdbcUrl.substring(lastSlash + 1);
        }
    }
    
    /**
     * Check if database is already initialized
     */
    public boolean isDatabaseInitialized() {
        try (Connection conn = dbConnection.getConnection();
             Statement stmt = conn.createStatement()) {
            
            // Check if categories table exists and has data
            ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM categories");
            if (rs.next() && rs.getInt(1) > 0) {
                return true;
            }
            
        } catch (SQLException e) {
            LOGGER.fine("Database not initialized: " + e.getMessage());
        }
        
        return false;
    }
    
    /**
     * Reset database (for testing purposes)
     */
    public void resetDatabase() throws SQLException {
        if (!dbConfig.getDatabaseUrl().contains("test")) {
            throw new IllegalStateException("Reset only allowed on test databases");
        }
        
        LOGGER.warning("Resetting test database...");
        
        String resetScript = """
            SET FOREIGN_KEY_CHECKS = 0;
            TRUNCATE TABLE audit_log;
            TRUNCATE TABLE bill_items;
            TRUNCATE TABLE bills;
            TRUNCATE TABLE customers;
            TRUNCATE TABLE store_inventory;
            TRUNCATE TABLE items;
            TRUNCATE TABLE categories;
            SET FOREIGN_KEY_CHECKS = 1;
            """;
        
        executeScript(resetScript, "Database reset");
        LOGGER.info("Test database reset completed");
    }
}
