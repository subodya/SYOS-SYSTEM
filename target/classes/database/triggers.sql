-- ============================================================================
-- src/main/resources/database/triggers.sql
-- SYOS Database Triggers for Automated Stock Management
-- ============================================================================

USE syos_db;

-- Set delimiter for stored procedures and triggers
DELIMITER //

-- ============================================================================
-- STORED PROCEDURES
-- ============================================================================

-- Enhanced reshelving procedure with intelligent stock rotation
CREATE PROCEDURE sp_reshelve_item(IN target_item_code VARCHAR(20))
BEGIN
    DECLARE done INT DEFAULT FALSE;
    DECLARE v_batch_id INT;
    DECLARE v_quantity INT;
    DECLARE v_purchase_date DATE;
    DECLARE v_expiry_date DATE;
    DECLARE v_cost_price DECIMAL(10,2);
    DECLARE pos_needed INT DEFAULT 100;
    DECLARE web_needed INT DEFAULT 100;
    DECLARE current_pos_stock INT DEFAULT 0;
    DECLARE current_web_stock INT DEFAULT 0;
    DECLARE v_item_exists INT DEFAULT 0;
    
    -- Check if item exists
    SELECT COUNT(*) INTO v_item_exists 
    FROM items 
    WHERE item_code = target_item_code AND is_active = TRUE;
    
    IF v_item_exists = 0 THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Item does not exist or is inactive';
    END IF;
    
    -- Calculate current shelf stock to determine actual need
    SELECT COALESCE(SUM(quantity), 0) INTO current_pos_stock
    FROM store_inventory 
    WHERE item_code = target_item_code AND status = 'SHELF_POS' AND quantity > 0;
    
    SELECT COALESCE(SUM(quantity), 0) INTO current_web_stock
    FROM store_inventory 
    WHERE item_code = target_item_code AND status = 'SHELF_WEB' AND quantity > 0;
    
    -- Adjust needed quantities based on current stock and capacity
    SET pos_needed = GREATEST(0, pos_needed - current_pos_stock);
    SET web_needed = GREATEST(0, web_needed - current_web_stock);
    
    -- Exit if shelves are already adequately stocked
    IF pos_needed = 0 AND web_needed = 0 THEN
        RETURN;
    END IF;
    
    -- Cursor for available batches with intelligent prioritization
    DECLARE batch_cursor CURSOR FOR
        SELECT batch_id, quantity, purchase_date, expiry_date, cost_price
        FROM store_inventory
        WHERE item_code = target_item_code 
          AND status = 'STORE' 
          AND quantity > 0
          AND (expiry_date IS NULL OR expiry_date > CURDATE())
        ORDER BY 
            -- Priority 1: Items expiring within 7 days (urgency)
            CASE 
                WHEN expiry_date IS NOT NULL AND expiry_date <= DATE_ADD(CURDATE(), INTERVAL 7 DAY) 
                THEN 1 
                ELSE 2 
            END,
            -- Priority 2: Within expiring soon category, sort by expiry date
            CASE 
                WHEN expiry_date IS NOT NULL AND expiry_date <= DATE_ADD(CURDATE(), INTERVAL 7 DAY) 
                THEN expiry_date 
                ELSE NULL 
            END ASC,
            -- Priority 3: For non-expiring soon items, use FIFO (oldest first)
            purchase_date ASC;
    
    DECLARE CONTINUE HANDLER FOR NOT FOUND SET done = TRUE;
    
    -- Start transaction
    START TRANSACTION;
    
    OPEN batch_cursor;
    
    reshelve_loop: LOOP
        FETCH batch_cursor INTO v_batch_id, v_quantity, v_purchase_date, v_expiry_date, v_cost_price;
        
        IF done THEN
            LEAVE reshelve_loop;
        END IF;
        
        -- Allocate to POS shelf first (higher priority)
        IF pos_needed > 0 AND v_quantity > 0 THEN
            SET @allocate_pos = LEAST(v_quantity, pos_needed);
            
            -- Create new POS shelf batch
            INSERT INTO store_inventory (item_code, purchase_date, expiry_date, quantity, cost_price, status)
            VALUES (target_item_code, v_purchase_date, v_expiry_date, @allocate_pos, v_cost_price, 'SHELF_POS');
            
            -- Reduce store batch quantity
            UPDATE store_inventory 
            SET quantity = quantity - @allocate_pos,
                updated_date = CURRENT_TIMESTAMP
            WHERE batch_id = v_batch_id;
            
            SET pos_needed = pos_needed - @allocate_pos;
            SET v_quantity = v_quantity - @allocate_pos;
        END IF;
        
        -- Allocate remaining to Web shelf
        IF web_needed > 0 AND v_quantity > 0 THEN
            SET @allocate_web = LEAST(v_quantity, web_needed);
            
            -- Create new Web shelf batch
            INSERT INTO store_inventory (item_code, purchase_date, expiry_date, quantity, cost_price, status)
            VALUES (target_item_code, v_purchase_date, v_expiry_date, @allocate_web, v_cost_price, 'SHELF_WEB');
            
            -- Reduce store batch quantity
            UPDATE store_inventory 
            SET quantity = quantity - @allocate_web,
                updated_date = CURRENT_TIMESTAMP
            WHERE batch_id = v_batch_id;
            
            SET web_needed = web_needed - @allocate_web;
        END IF;
        
        -- Exit if both shelves are adequately stocked
        IF pos_needed = 0 AND web_needed = 0 THEN
            LEAVE reshelve_loop;
        END IF;
        
    END LOOP;
    
    CLOSE batch_cursor;
    
    -- Clean up zero-quantity store batches
    DELETE FROM store_inventory 
    WHERE item_code = target_item_code 
      AND quantity = 0 
      AND status = 'STORE';
    
    -- Log the reshelving operation
    INSERT INTO audit_log (table_name, operation, record_id, new_values, changed_by)
    VALUES ('store_inventory', 'UPDATE', target_item_code, 
            JSON_OBJECT('pos_allocated', 100 - pos_needed, 'web_allocated', 100 - web_needed), 
            'SYSTEM_RESHELVE');
    
    COMMIT;
    
END//

-- Procedure to handle expired items automatically
CREATE PROCEDURE sp_handle_expired_items()
BEGIN
    DECLARE expired_count INT DEFAULT 0;
    DECLARE v_total_expired_quantity INT DEFAULT 0;
    
    -- Mark expired items and calculate totals
    UPDATE store_inventory 
    SET status = 'EXPIRED',
        updated_date = CURRENT_TIMESTAMP
    WHERE expiry_date < CURDATE() 
      AND status IN ('STORE', 'SHELF_POS', 'SHELF_WEB')
      AND expiry_date IS NOT NULL;
    
    -- Get count and quantity of expired items
    SELECT ROW_COUNT() INTO expired_count;
    
    SELECT COALESCE(SUM(quantity), 0) INTO v_total_expired_quantity
    FROM store_inventory 
    WHERE status = 'EXPIRED' 
      AND updated_date >= CURDATE();
    
    -- Log the cleanup operation
    INSERT INTO audit_log (table_name, operation, record_id, new_values, changed_by)
    VALUES ('store_inventory', 'UPDATE', 'BULK_EXPIRE', 
            JSON_OBJECT('expired_batches', expired_count, 'total_quantity', v_total_expired_quantity), 
            'SYSTEM_CLEANUP');
    
    -- Return summary information
    SELECT expired_count as expired_batches_count, 
           v_total_expired_quantity as total_expired_quantity;
           
END//

-- Procedure for daily maintenance operations
CREATE PROCEDURE sp_daily_maintenance()
BEGIN
    DECLARE v_maintenance_date DATE DEFAULT CURDATE();
    DECLARE v_items_processed INT DEFAULT 0;
    DECLARE done INT DEFAULT FALSE;
    DECLARE v_item_code VARCHAR(20);
    
    -- Cursor for all active items
    DECLARE item_cursor CURSOR FOR
        SELECT DISTINCT i.item_code 
        FROM items i
        INNER JOIN store_inventory si ON i.item_code = si.item_code
        WHERE i.is_active = TRUE 
          AND si.status = 'STORE' 
          AND si.quantity > 0;
    
    DECLARE CONTINUE HANDLER FOR NOT FOUND SET done = TRUE;
    
    START TRANSACTION;
    
    -- 1. Handle expired items first
    CALL sp_handle_expired_items();
    
    -- 2. Perform reshelving for all items that have store inventory
    OPEN item_cursor;
    
    maintenance_loop: LOOP
        FETCH item_cursor INTO v_item_code;
        
        IF done THEN
            LEAVE maintenance_loop;
        END IF;
        
        -- Reshelve each item
        CALL sp_reshelve_item(v_item_code);
        SET v_items_processed = v_items_processed + 1;
        
    END LOOP;
    
    CLOSE item_cursor;
    
    -- 3. Log maintenance completion
    INSERT INTO audit_log (table_name, operation, record_id, new_values, changed_by)
    VALUES ('system_maintenance', 'INSERT', v_maintenance_date, 
            JSON_OBJECT('items_processed', v_items_processed, 'maintenance_date', v_maintenance_date), 
            'SYSTEM_MAINTENANCE');
    
    COMMIT;
    
    -- Return maintenance summary
    SELECT v_maintenance_date as maintenance_date, 
           v_items_processed as items_processed,
           'Daily maintenance completed successfully' as status;
           
END//

-- Procedure to check and alert for low stock items
CREATE PROCEDURE sp_check_reorder_levels()
BEGIN
    SELECT 
        i.item_code,
        i.item_name,
        i.category_code,
        i.reorder_level,
        COALESCE(SUM(CASE WHEN si.status = 'STORE' THEN si.quantity ELSE 0 END), 0) as store_quantity,
        COALESCE(SUM(CASE WHEN si.status = 'SHELF_POS' THEN si.quantity ELSE 0 END), 0) as pos_quantity,
        COALESCE(SUM(CASE WHEN si.status = 'SHELF_WEB' THEN si.quantity ELSE 0 END), 0) as web_quantity,
        COALESCE(SUM(si.quantity), 0) as total_quantity,
        (COALESCE(SUM(si.quantity), 0) - i.reorder_level) as stock_difference,
        CASE 
            WHEN COALESCE(SUM(si.quantity), 0) = 0 THEN 'OUT_OF_STOCK'
            WHEN COALESCE(SUM(si.quantity), 0) <= i.reorder_level * 0.2 THEN 'CRITICAL'
            WHEN COALESCE(SUM(si.quantity), 0) <= i.reorder_level * 0.5 THEN 'LOW'
            WHEN COALESCE(SUM(si.quantity), 0) <= i.reorder_level THEN 'REORDER'
            ELSE 'ADEQUATE'
        END as stock_status
    FROM items i
    LEFT JOIN store_inventory si ON i.item_code = si.item_code 
        AND si.status IN ('STORE', 'SHELF_POS', 'SHELF_WEB')
        AND si.quantity > 0
    WHERE i.is_active = TRUE
    GROUP BY i.item_code, i.item_name, i.category_code, i.reorder_level
    HAVING COALESCE(SUM(si.quantity), 0) <= i.reorder_level
    ORDER BY 
        CASE 
            WHEN COALESCE(SUM(si.quantity), 0) = 0 THEN 1
            WHEN COALESCE(SUM(si.quantity), 0) <= i.reorder_level * 0.2 THEN 2
            WHEN COALESCE(SUM(si.quantity), 0) <= i.reorder_level * 0.5 THEN 3
            ELSE 4
        END,
        i.category_code,
        i.item_code;
END//

-- ============================================================================
-- TRIGGERS
-- ============================================================================

-- Trigger for automatic reshelving when new inventory is added
CREATE TRIGGER trg_auto_reshelve_new_inventory
    AFTER INSERT ON store_inventory
    FOR EACH ROW
BEGIN
    -- Only trigger reshelving for items added to store
    IF NEW.status = 'STORE' AND NEW.quantity > 0 THEN
        -- Call reshelving procedure asynchronously (in practice, this would be queued)
        CALL sp_reshelve_item(NEW.item_code);
    END IF;
END//
-- Trigger for inventory validation on insert
CREATE TRIGGER trg_validate_store_inventory
    BEFORE INSERT ON store_inventory
    FOR EACH ROW
BEGIN
    -- Quantity check
    IF NEW.quantity < 0 THEN
        SIGNAL SQLSTATE '45000'
        SET MESSAGE_TEXT = 'Inventory quantity cannot be negative';
    END IF;

    -- Cost price check
    IF NEW.cost_price < 0 THEN
        SIGNAL SQLSTATE '45000'
        SET MESSAGE_TEXT = 'Cost price cannot be negative';
    END IF;

    -- Expiry must be after purchase
    IF NEW.expiry_date IS NOT NULL AND NEW.expiry_date <= NEW.purchase_date THEN
        SIGNAL SQLSTATE '45000'
        SET MESSAGE_TEXT = 'Expiry date must be after purchase date';
    END IF;

    -- Purchase date must not be in the future
    IF NEW.purchase_date > CURDATE() THEN
        SIGNAL SQLSTATE '45000'
        SET MESSAGE_TEXT = 'Purchase date cannot be in the future';
    END IF;
END//
-- Trigger for inventory quantity validation
CREATE TRIGGER trg_validate_inventory_quantity
    BEFORE UPDATE ON store_inventory
    FOR EACH ROW
BEGIN
    -- Prevent negative quantities
    IF NEW.quantity < 0 THEN
        SIGNAL SQLSTATE '45000' 
        SET MESSAGE_TEXT = 'Inventory quantity cannot be negative';
    END IF;
    -- Prevent negative cost price
    IF NEW.cost_price < 0 THEN
    SIGNAL SQLSTATE '45000'
    SET MESSAGE_TEXT = 'Cost price cannot be negative';
    END IF;
    -- Expiry must be after purchase
    IF NEW.expiry_date IS NOT NULL AND NEW.expiry_date <= NEW.purchase_date THEN
        SIGNAL SQLSTATE '45000'
        SET MESSAGE_TEXT = 'Expiry date must be after purchase date';
    END IF;

    -- Purchase date must not be in the future
    IF NEW.purchase_date > CURDATE() THEN
        SIGNAL SQLSTATE '45000'
        SET MESSAGE_TEXT = 'Purchase date cannot be in the future';
    END IF;

    -- Update timestamp
    SET NEW.updated_date = CURRENT_TIMESTAMP;
END//

-- Trigger for bill validation
CREATE TRIGGER trg_validate_bill_amounts_insert
    BEFORE INSERT ON bills
    FOR EACH ROW
BEGIN
    -- Validate that change calculation is correct
    IF NEW.change_amount != (NEW.cash_tendered - NEW.total_amount + NEW.discount_amount) THEN
        SIGNAL SQLSTATE '45000' 
        SET MESSAGE_TEXT = 'Invalid change calculation in bill';
    END IF;
    
    -- Validate that cash tendered is sufficient
    IF NEW.cash_tendered < (NEW.total_amount - NEW.discount_amount) THEN
        SIGNAL SQLSTATE '45000' 
        SET MESSAGE_TEXT = 'Insufficient cash tendered';
    END IF;
    
    -- Validate discount doesn't exceed total
    IF NEW.discount_amount > NEW.total_amount THEN
        SIGNAL SQLSTATE '45000' 
        SET MESSAGE_TEXT = 'Discount amount cannot exceed total amount';
    END IF;
END//
-- For update
CREATE TRIGGER trg_validate_bill_amounts_update
    BEFORE UPDATE ON bills
    FOR EACH ROW
BEGIN
    IF NEW.change_amount != (NEW.cash_tendered - NEW.total_amount + NEW.discount_amount) THEN
        SIGNAL SQLSTATE '45000' 
        SET MESSAGE_TEXT = 'Invalid change calculation in bill';
    END IF;

    IF NEW.cash_tendered < (NEW.total_amount - NEW.discount_amount) THEN
        SIGNAL SQLSTATE '45000' 
        SET MESSAGE_TEXT = 'Insufficient cash tendered';
    END IF;

    IF NEW.discount_amount > NEW.total_amount THEN
        SIGNAL SQLSTATE '45000' 
        SET MESSAGE_TEXT = 'Discount amount cannot exceed total amount';
    END IF;
END//

-- Trigger for audit logging on critical table changes
CREATE TRIGGER trg_audit_inventory_changes
    AFTER UPDATE ON store_inventory
    FOR EACH ROW
BEGIN
    -- Log significant inventory changes
    IF OLD.quantity != NEW.quantity OR OLD.status != NEW.status THEN
        INSERT INTO audit_log (table_name, operation, record_id, old_values, new_values, changed_by)
        VALUES ('store_inventory', 'UPDATE', NEW.batch_id,
                JSON_OBJECT('quantity', OLD.quantity, 'status', OLD.status),
                JSON_OBJECT('quantity', NEW.quantity, 'status', NEW.status),
                USER());
    END IF;
END//

-- Trigger for item activation/deactivation logging
CREATE TRIGGER trg_audit_item_status_changes
    AFTER UPDATE ON items
    FOR EACH ROW
BEGIN
    -- Log item status changes
    IF OLD.is_active != NEW.is_active THEN
        INSERT INTO audit_log (table_name, operation, record_id, old_values, new_values, changed_by)
        VALUES ('items', 'UPDATE', NEW.item_code,
                JSON_OBJECT('is_active', OLD.is_active),
                JSON_OBJECT('is_active', NEW.is_active),
                USER());
    END IF;
END//

-- Trigger to prevent deletion of items with existing inventory
CREATE TRIGGER trg_prevent_item_deletion_with_inventory
    BEFORE UPDATE ON items
    FOR EACH ROW
BEGIN
    DECLARE inventory_count INT DEFAULT 0;
    
    -- If deactivating an item, check for existing inventory
    IF OLD.is_active = TRUE AND NEW.is_active = FALSE THEN
        SELECT COUNT(*) INTO inventory_count
        FROM store_inventory 
        WHERE item_code = NEW.item_code 
          AND quantity > 0 
          AND status IN ('STORE', 'SHELF_POS', 'SHELF_WEB');
        
        IF inventory_count > 0 THEN
            SIGNAL SQLSTATE '45000' 
            SET MESSAGE_TEXT = 'Cannot deactivate item with existing inventory';
        END IF;
    END IF;
END//

-- Reset delimiter
DELIMITER ;

-- ============================================================================
-- Create scheduled events for automated maintenance (if event scheduler is enabled)
-- ============================================================================

-- Daily maintenance event (runs at 2 AM daily)
-- Note: Event scheduler must be enabled: SET GLOBAL event_scheduler = ON;
CREATE EVENT IF NOT EXISTS evt_daily_maintenance
ON SCHEDULE EVERY 1 DAY
STARTS TIMESTAMP(CURRENT_DATE) + INTERVAL 2 HOUR
DO
  CALL sp_daily_maintenance();


-- Hourly stock level check during business hours
DELIMITER //

CREATE PROCEDURE sp_hourly_stock_check()
BEGIN
    DECLARE low_stock_count INT DEFAULT 0;

    SELECT COUNT(*) INTO low_stock_count
    FROM (
        SELECT i.item_code
        FROM items i
        LEFT JOIN store_inventory si ON i.item_code = si.item_code 
            AND si.status IN ('STORE', 'SHELF_POS', 'SHELF_WEB')
            AND si.quantity > 0
        WHERE i.is_active = TRUE
        GROUP BY i.item_code, i.reorder_level
        HAVING COALESCE(SUM(si.quantity), 0) <= i.reorder_level
    ) AS low_stock_items;

    IF low_stock_count > 0 THEN
        INSERT INTO audit_log (table_name, operation, record_id, new_values, changed_by)
        VALUES ('stock_alert', 'INSERT', CONCAT('ALERT_', CURDATE(), '_', HOUR(NOW())),
                JSON_OBJECT('low_stock_items', low_stock_count, 'alert_time', NOW()), 
                'SYSTEM_MONITOR');
    END IF;
END //

DELIMITER ;

-- Step 2: Create the event to call the procedure
CREATE EVENT IF NOT EXISTS evt_hourly_stock_check
ON SCHEDULE EVERY 1 HOUR
STARTS CURRENT_TIMESTAMP + INTERVAL 1 HOUR
DO
  CALL sp_hourly_stock_check();
-- ============================================================================
-- INDEXES FOR PERFORMANCE OPTIMIZATION
-- ============================================================================

-- Additional indexes for trigger performance
CREATE INDEX IF NOT EXISTS idx_inventory_item_status_quantity 
ON store_inventory (item_code, status, quantity);

CREATE INDEX IF NOT EXISTS idx_inventory_expiry_status 
ON store_inventory (expiry_date, status);

CREATE INDEX IF NOT EXISTS idx_inventory_purchase_status 
ON store_inventory (purchase_date, status);

CREATE INDEX IF NOT EXISTS idx_bills_date_type 
ON bills (DATE(bill_date), transaction_type);

CREATE INDEX IF NOT EXISTS idx_audit_log_date_table 
ON audit_log (DATE(change_date), table_name);
