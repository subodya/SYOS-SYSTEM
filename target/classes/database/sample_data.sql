-- ============================================================================
-- SYOS Sample Data Script
-- src/main/resources/database/sample_data.sql
-- ============================================================================

USE syos_db;

-- Disable foreign key checks temporarily for data loading
SET FOREIGN_KEY_CHECKS = 0;

-- ============================================================================
-- 1. CATEGORIES DATA
-- ============================================================================

-- Root Categories
INSERT IGNORE INTO categories (category_code, category_name, parent_category, description) VALUES 
('FOD', 'Food Items', NULL, 'All consumable food products and beverages'),
('PAP', 'Paper Products', NULL, 'Stationery, office supplies, and paper goods'),
('CLN', 'Cleaning Products', NULL, 'Household and commercial cleaning supplies'),
('ELC', 'Electronics', NULL, 'Electronic items, accessories, and gadgets'),
('HOM', 'Home & Garden', NULL, 'Home improvement and gardening supplies'),
('PER', 'Personal Care', NULL, 'Personal hygiene and care products');

-- Sub-Categories for Food
INSERT IGNORE INTO categories (category_code, category_name, parent_category, description) VALUES 
('RIC', 'Rice Products', 'FOD', 'All varieties of rice and rice products'),
('VEG', 'Vegetables', 'FOD', 'Fresh, frozen, and canned vegetables'),
('FRT', 'Fruits', 'FOD', 'Fresh, dried, and canned fruits'),
('DAI', 'Dairy Products', 'FOD', 'Milk, cheese, yogurt, and dairy items'),
('MEA', 'Meat & Fish', 'FOD', 'Fresh and frozen meat, poultry, and seafood'),
('BEV', 'Beverages', 'FOD', 'Soft drinks, juices, tea, and coffee'),
('SNA', 'Snacks', 'FOD', 'Chips, biscuits, chocolates, and snack foods'),
('CON', 'Condiments', 'FOD', 'Sauces, spices, and cooking ingredients');

-- Sub-Categories for Paper Products
INSERT IGNORE INTO categories (category_code, category_name, parent_category, description) VALUES 
('STA', 'Stationery', 'PAP', 'Office and school stationery supplies'),
('TIS', 'Tissue Papers', 'PAP', 'Facial tissues, toilet paper, and napkins'),
('PAC', 'Packaging', 'PAP', 'Boxes, bags, and packaging materials');

-- Sub-Categories for Cleaning
INSERT IGNORE INTO categories (category_code, category_name, parent_category, description) VALUES 
('DET', 'Detergents', 'CLN', 'Laundry and dishwashing detergents'),
('DIS', 'Disinfectants', 'CLN', 'Surface cleaners and disinfectant products'),
('FLO', 'Floor Care', 'CLN', 'Floor cleaners, wax, and maintenance products');

-- Sub-Categories for Electronics
INSERT IGNORE INTO categories (category_code, category_name, parent_category, description) VALUES 
('BAT', 'Batteries', 'ELC', 'All types of batteries and power cells'),
('BLB', 'Light Bulbs', 'ELC', 'LED, CFL, and incandescent light bulbs'),
('CAB', 'Cables', 'ELC', 'USB, power, and data cables'),
('ACC', 'Accessories', 'ELC', 'Phone cases, chargers, and electronic accessories');

-- Sub-Categories for Personal Care
INSERT IGNORE INTO categories (category_code, category_name, parent_category, description) VALUES 
('SHA', 'Shampoo & Care', 'PER', 'Hair care products and treatments'),
('SOA', 'Soap & Body', 'PER', 'Bath soaps, shower gels, and body care'),
('DEN', 'Dental Care', 'PER', 'Toothpaste, toothbrushes, and oral care');

-- ============================================================================
-- 2. COMPREHENSIVE ITEMS DATA
-- ============================================================================

-- Rice Products
INSERT IGNORE INTO items (item_code, item_name, category_code, base_price, reorder_level, unit_type, attributes) VALUES 
('FOD-RIC-0001-5KG', 'Premium Basmati Rice 5kg', 'RIC', 850.00, 50, 'BAG', '{"weight": "5kg", "brand": "Premium", "origin": "India", "grain_type": "long"}'),
('FOD-RIC-0002-10KG', 'Red Rice 10kg', 'RIC', 1200.00, 30, 'BAG', '{"weight": "10kg", "type": "red", "organic": true, "origin": "Local"}'),
('FOD-RIC-0003-2KG', 'White Rice 2kg', 'RIC', 420.00, 75, 'BAG', '{"weight": "2kg", "type": "white", "local": true, "grade": "A"}'),
('FOD-RIC-0004-1KG', 'Jasmine Rice 1kg', 'RIC', 380.00, 60, 'BAG', '{"weight": "1kg", "fragrant": true, "origin": "Thailand"}'),
('FOD-RIC-0005-25KG', 'Bulk White Rice 25kg', 'RIC', 2800.00, 15, 'BAG', '{"weight": "25kg", "bulk": true, "commercial": true}');

-- Vegetables
INSERT IGNORE INTO items (item_code, item_name, category_code, base_price, reorder_level, unit_type, attributes) VALUES 
('FOD-VEG-0001-1KG', 'Fresh Tomatoes 1kg', 'VEG', 150.00, 20, 'KG', '{"weight": "1kg", "perishable": true, "organic": false}'),
('FOD-VEG-0002-1KG', 'Red Onions 1kg', 'VEG', 120.00, 25, 'KG', '{"weight": "1kg", "local": true, "storage_type": "dry"}'),
('FOD-VEG-0003-500G', 'Green Beans 500g', 'VEG', 180.00, 15, 'PACK', '{"weight": "500g", "fresh": true, "seasonal": true}'),
('FOD-VEG-0004-1KG', 'Potatoes 1kg', 'VEG', 100.00, 30, 'KG', '{"weight": "1kg", "variety": "red", "local": true}'),
('FOD-VEG-0005-500G', 'Carrots 500g', 'VEG', 140.00, 20, 'PACK', '{"weight": "500g", "organic": true, "baby_carrots": false}');

-- Fruits
INSERT IGNORE INTO items (item_code, item_name, category_code, base_price, reorder_level, unit_type, attributes) VALUES 
('FOD-FRT-0001-1KG', 'Bananas 1kg', 'FRT', 200.00, 25, 'KG', '{"weight": "1kg", "ripeness": "medium", "local": true}'),
('FOD-FRT-0002-1KG', 'Apples Red 1kg', 'FRT', 450.00, 20, 'KG', '{"weight": "1kg", "variety": "red_delicious", "imported": true}'),
('FOD-FRT-0003-1KG', 'Oranges 1kg', 'FRT', 280.00, 30, 'KG', '{"weight": "1kg", "juicy": true, "vitamin_c": "high"}'),
('FOD-FRT-0004-500G', 'Grapes Green 500g', 'FRT', 320.00, 15, 'PACK', '{"weight": "500g", "seedless": true, "sweet": true}');

-- Dairy Products
INSERT IGNORE INTO items (item_code, item_name, category_code, base_price, reorder_level, unit_type, attributes) VALUES 
('FOD-DAI-0001-1L', 'Fresh Milk 1L', 'DAI', 200.00, 15, 'BOTTLE', '{"volume": "1L", "fat_content": "3.5%", "pasteurized": true}'),
('FOD-DAI-0002-500ML', 'Plain Yogurt 500ml', 'DAI', 180.00, 20, 'CUP', '{"volume": "500ml", "probiotic": true, "low_fat": false}'),
('FOD-DAI-0003-200G', 'Cheddar Cheese 200g', 'DAI', 350.00, 12, 'PACK', '{"weight": "200g", "aged": "6_months", "sharp": true}'),
('FOD-DAI-0004-500ML', 'Coconut Milk 500ml', 'DAI', 220.00, 18, 'CAN', '{"volume": "500ml", "coconut": true, "thick": true}');

-- Beverages
INSERT IGNORE INTO items (item_code, item_name, category_code, base_price, reorder_level, unit_type, attributes) VALUES 
('FOD-BEV-0001-1L', 'Coca Cola 1L', 'BEV', 180.00, 40, 'BOTTLE', '{"volume": "1L", "carbonated": true, "brand": "Coca-Cola"}'),
('FOD-BEV-0002-500ML', 'Orange Juice 500ml', 'BEV', 150.00, 30, 'BOTTLE', '{"volume": "500ml", "100%_juice": true, "no_sugar_added": true}'),
('FOD-BEV-0003-1L', 'Mineral Water 1L', 'BEV', 80.00, 60, 'BOTTLE', '{"volume": "1L", "mineral": true, "spring_water": true}'),
('FOD-BEV-0004-200G', 'Ceylon Tea 200g', 'BEV', 320.00, 25, 'PACK', '{"weight": "200g", "ceylon": true, "black_tea": true}');

-- Snacks
INSERT IGNORE INTO items (item_code, item_name, category_code, base_price, reorder_level, unit_type, attributes) VALUES 
('FOD-SNA-0001-100G', 'Potato Chips 100g', 'SNA', 120.00, 50, 'PACK', '{"weight": "100g", "flavor": "original", "crispy": true}'),
('FOD-SNA-0002-200G', 'Chocolate Biscuits 200g', 'SNA', 180.00, 40, 'PACK', '{"weight": "200g", "chocolate": true, "sweet": true}'),
('FOD-SNA-0003-150G', 'Mixed Nuts 150g', 'SNA', 450.00, 20, 'PACK', '{"weight": "150g", "mixed": true, "roasted": true}'),
('FOD-SNA-0004-50G', 'Chocolate Bar 50g', 'SNA', 80.00, 80, 'BAR', '{"weight": "50g", "milk_chocolate": true, "brand": "local"}');

-- Paper Products - Stationery
INSERT IGNORE INTO items (item_code, item_name, category_code, base_price, reorder_level, unit_type, attributes) VALUES 
('PAP-STA-0001-A4R500', 'A4 Paper Red 500gsm', 'STA', 25.00, 100, 'SHEET', '{"size": "A4", "color": "red", "weight": "500gsm", "brand": "ColorMax"}'),
('PAP-STA-0002-A4W80', 'A4 Paper White 80gsm', 'STA', 15.00, 200, 'SHEET', '{"size": "A4", "color": "white", "weight": "80gsm", "multipurpose": true}'),
('PAP-STA-0003-PEN', 'Ball Point Pen Blue', 'STA', 35.00, 150, 'PIECE', '{"color": "blue", "tip": "medium", "brand": "local"}'),
('PAP-STA-0004-PENCIL', 'HB Pencils Set of 12', 'STA', 120.00, 60, 'SET', '{"count": 12, "hardness": "HB", "brand": "quality"}'),
('PAP-STA-0005-NOTE', 'Spiral Notebook A5', 'STA', 180.00, 40, 'BOOK', '{"size": "A5", "pages": 200, "spiral": true}');

-- Paper Products - Tissue
INSERT IGNORE INTO items (item_code, item_name, category_code, base_price, reorder_level, unit_type, attributes) VALUES 
('PAP-TIS-0001-200S', 'Facial Tissue 200 sheets', 'TIS', 180.00, 60, 'BOX', '{"sheets": 200, "layers": 2, "softness": "premium"}'),
('PAP-TIS-0002-ROLL', 'Toilet Paper 4 Rolls', 'TIS', 220.00, 40, 'PACK', '{"rolls": 4, "ply": 2, "length": "200m"}'),
('PAP-TIS-0003-NAPKIN', 'Paper Napkins 100pcs', 'TIS', 150.00, 50, 'PACK', '{"count": 100, "size": "dinner", "absorbent": true}');

-- Cleaning Products - Detergents
INSERT IGNORE INTO items (item_code, item_name, category_code, base_price, reorder_level, unit_type, attributes) VALUES 
('CLN-DET-0001-1L', 'Liquid Detergent 1L', 'DET', 380.00, 25, 'BOTTLE', '{"volume": "1L", "type": "liquid", "scent": "lavender"}'),
('CLN-DET-0002-500ML', 'Dishwashing Liquid 500ml', 'DET', 220.00, 40, 'BOTTLE', '{"volume": "500ml", "type": "dish_liquid", "antibacterial": true}'),
('CLN-DET-0003-1KG', 'Washing Powder 1kg', 'DET', 320.00, 30, 'BOX', '{"weight": "1kg", "powder": true, "whitening": true}'),
('CLN-DET-0004-2L', 'Fabric Softener 2L', 'DET', 450.00, 20, 'BOTTLE', '{"volume": "2L", "softener": true, "fresh_scent": true}');

-- Cleaning Products - Disinfectants
INSERT IGNORE INTO items (item_code, item_name, category_code, base_price, reorder_level, unit_type, attributes) VALUES 
('CLN-DIS-0001-250ML', 'Surface Disinfectant 250ml', 'DIS', 320.00, 30, 'BOTTLE', '{"volume": "250ml", "kills_germs": "99.9%", "surface_safe": true}'),
('CLN-DIS-0002-500ML', 'Floor Cleaner 500ml', 'DIS', 280.00, 35, 'BOTTLE', '{"volume": "500ml", "floor_safe": true, "fresh_scent": true}'),
('CLN-DIS-0003-1L', 'Multi-Purpose Cleaner 1L', 'DIS', 420.00, 25, 'BOTTLE', '{"volume": "1L", "multi_purpose": true, "concentrated": true}');

-- Electronics - Batteries
INSERT IGNORE INTO items (item_code, item_name, category_code, base_price, reorder_level, unit_type, attributes) VALUES 
('ELC-BAT-0001-AA4', 'AA Alkaline Batteries 4-pack', 'BAT', 450.00, 40, 'PACK', '{"type": "AA", "technology": "alkaline", "count": 4}'),
('ELC-BAT-0002-AAA4', 'AAA Alkaline Batteries 4-pack', 'BAT', 420.00, 35, 'PACK', '{"type": "AAA", "technology": "alkaline", "count": 4}'),
('ELC-BAT-0003-9V', '9V Battery Single', 'BAT', 180.00, 25, 'PIECE', '{"type": "9V", "technology": "alkaline", "long_lasting": true}'),
('ELC-BAT-0004-CR2032', 'CR2032 Coin Battery', 'BAT', 120.00, 30, 'PIECE', '{"type": "CR2032", "lithium": true, "watch_battery": true}');

-- Electronics - Light Bulbs
INSERT IGNORE INTO items (item_code, item_name, category_code, base_price, reorder_level, unit_type, attributes) VALUES 
('ELC-BLB-0001-LED9W', 'LED Bulb 9W Cool White', 'BLB', 320.00, 30, 'PIECE', '{"wattage": "9W", "type": "LED", "color": "cool_white"}'),
('ELC-BLB-0002-LED12W', 'LED Bulb 12W Warm White', 'BLB', 380.00, 25, 'PIECE', '{"wattage": "12W", "type": "LED", "color": "warm_white"}'),
('ELC-BLB-0003-CFL15W', 'CFL Bulb 15W White', 'BLB', 250.00, 20, 'PIECE', '{"wattage": "15W", "type": "CFL", "energy_saving": true}');

-- Personal Care - Shampoo & Care
INSERT IGNORE INTO items (item_code, item_name, category_code, base_price, reorder_level, unit_type, attributes) VALUES 
('PER-SHA-0001-400ML', 'Herbal Shampoo 400ml', 'SHA', 480.00, 25, 'BOTTLE', '{"volume": "400ml", "herbal": true, "for_all_hair": true}'),
('PER-SHA-0002-200ML', 'Anti-Dandruff Shampoo 200ml', 'SHA', 520.00, 20, 'BOTTLE', '{"volume": "200ml", "anti_dandruff": true, "medicated": true}'),
('PER-SHA-0003-300ML', 'Hair Conditioner 300ml', 'SHA', 380.00, 22, 'BOTTLE', '{"volume": "300ml", "conditioner": true, "moisturizing": true}');

-- Personal Care - Soap & Body
INSERT IGNORE INTO items (item_code, item_name, category_code, base_price, reorder_level, unit_type, attributes) VALUES 
('PER-SOA-0001-100G', 'Herbal Soap 100g', 'SOA', 120.00, 50, 'BAR', '{"weight": "100g", "herbal": true, "natural": true}'),
('PER-SOA-0002-250ML', 'Body Wash 250ml', 'SOA', 320.00, 30, 'BOTTLE', '{"volume": "250ml", "moisturizing": true, "fresh_scent": true}'),
('PER-SOA-0003-150G', 'Antibacterial Soap 150g', 'SOA', 180.00, 40, 'BAR', '{"weight": "150g", "antibacterial": true, "protection": "12hrs"}');

-- Personal Care - Dental Care
INSERT IGNORE INTO items (item_code, item_name, category_code, base_price, reorder_level, unit_type, attributes) VALUES 
('PER-DEN-0001-100ML', 'Fluoride Toothpaste 100ml', 'DEN', 180.00, 60, 'TUBE', '{"volume": "100ml", "fluoride": true, "cavity_protection": true}'),
('PER-DEN-0002-BRUSH', 'Soft Bristle Toothbrush', 'DEN', 80.00, 80, 'PIECE', '{"bristle": "soft", "ergonomic": true, "color": "assorted"}'),
('PER-DEN-0003-500ML', 'Mouthwash 500ml', 'DEN', 250.00, 25, 'BOTTLE', '{"volume": "500ml", "antiseptic": true, "fresh_breath": true}');

-- ============================================================================
-- 3. SAMPLE INVENTORY BATCHES
-- ============================================================================

-- Current date batches (Fresh stock)
INSERT IGNORE INTO store_inventory (item_code, purchase_date, expiry_date, quantity, cost_price, status) VALUES 
-- Rice products (Long shelf life)
('FOD-RIC-0001-5KG', CURDATE(), DATE_ADD(CURDATE(), INTERVAL 365 DAY), 200, 700.00, 'STORE'),
('FOD-RIC-0002-10KG', CURDATE(), DATE_ADD(CURDATE(), INTERVAL 365 DAY), 150, 980.00, 'STORE'),
('FOD-RIC-0003-2KG', CURDATE(), DATE_ADD(CURDATE(), INTERVAL 365 DAY), 300, 350.00, 'STORE'),
('FOD-RIC-0004-1KG', CURDATE(), DATE_ADD(CURDATE(), INTERVAL 365 DAY), 180, 320.00, 'STORE'),

-- Fresh produce (Short shelf life)
('FOD-VEG-0001-1KG', CURDATE(), DATE_ADD(CURDATE(), INTERVAL 5 DAY), 50, 120.00, 'STORE'),
('FOD-VEG-0002-1KG', CURDATE(), DATE_ADD(CURDATE(), INTERVAL 14 DAY), 80, 100.00, 'STORE'),
('FOD-VEG-0004-1KG', CURDATE(), DATE_ADD(CURDATE(), INTERVAL 30 DAY), 120, 85.00, 'STORE'),
('FOD-FRT-0001-1KG', CURDATE(), DATE_ADD(CURDATE(), INTERVAL 7 DAY), 60, 180.00, 'STORE'),
('FOD-FRT-0002-1KG', CURDATE(), DATE_ADD(CURDATE(), INTERVAL 10 DAY), 40, 380.00, 'STORE'),

-- Dairy products (Medium shelf life)
('FOD-DAI-0001-1L', CURDATE(), DATE_ADD(CURDATE(), INTERVAL 7 DAY), 80, 160.00, 'STORE'),
('FOD-DAI-0002-500ML', CURDATE(), DATE_ADD(CURDATE(), INTERVAL 14 DAY), 60, 150.00, 'STORE'),
('FOD-DAI-0003-200G', CURDATE(), DATE_ADD(CURDATE(), INTERVAL 30 DAY), 40, 280.00, 'STORE'),

-- Beverages
('FOD-BEV-0001-1L', CURDATE(), DATE_ADD(CURDATE(), INTERVAL 180 DAY), 100, 150.00, 'STORE'),
('FOD-BEV-0002-500ML', CURDATE(), DATE_ADD(CURDATE(), INTERVAL 90 DAY), 80, 120.00, 'STORE'),
('FOD-BEV-0003-1L', CURDATE(), DATE_ADD(CURDATE(), INTERVAL 730 DAY), 200, 65.00, 'STORE'),

-- Snacks
('FOD-SNA-0001-100G', CURDATE(), DATE_ADD(CURDATE(), INTERVAL 180 DAY), 150, 100.00, 'STORE'),
('FOD-SNA-0002-200G', CURDATE(), DATE_ADD(CURDATE(), INTERVAL 365 DAY), 120, 150.00, 'STORE'),
('FOD-SNA-0004-50G', CURDATE(), DATE_ADD(CURDATE(), INTERVAL 270 DAY), 200, 65.00, 'STORE'),

-- Paper products (No expiry)
('PAP-STA-0002-A4W80', CURDATE(), NULL, 1000, 12.00, 'STORE'),
('PAP-STA-0001-A4R500', CURDATE(), NULL, 500, 20.00, 'STORE'),
('PAP-STA-0003-PEN', CURDATE(), NULL, 200, 28.00, 'STORE'),
('PAP-TIS-0001-200S', CURDATE(), NULL, 150, 150.00, 'STORE'),

-- Cleaning products
('CLN-DET-0001-1L', CURDATE(), DATE_ADD(CURDATE(), INTERVAL 730 DAY), 80, 320.00, 'STORE'),
('CLN-DET-0002-500ML', CURDATE(), DATE_ADD(CURDATE(), INTERVAL 730 DAY), 100, 180.00, 'STORE'),
('CLN-DIS-0001-250ML', CURDATE(), DATE_ADD(CURDATE(), INTERVAL 730 DAY), 60, 280.00, 'STORE'),

-- Electronics
('ELC-BAT-0001-AA4', CURDATE(), DATE_ADD(CURDATE(), INTERVAL 1460 DAY), 100, 380.00, 'STORE'),
('ELC-BAT-0002-AAA4', CURDATE(), DATE_ADD(CURDATE(), INTERVAL 1460 DAY), 80, 350.00, 'STORE'),
('ELC-BLB-0001-LED9W', CURDATE(), NULL, 60, 280.00, 'STORE'),

-- Personal care products
('PER-SHA-0001-400ML', CURDATE(), DATE_ADD(CURDATE(), INTERVAL 730 DAY), 50, 420.00, 'STORE'),
('PER-SOA-0001-100G', CURDATE(), DATE_ADD(CURDATE(), INTERVAL 1095 DAY), 100, 100.00, 'STORE'),
('PER-DEN-0001-100ML', CURDATE(), DATE_ADD(CURDATE(), INTERVAL 730 DAY), 120, 150.00, 'STORE'),

-- Some items already on shelves (showing stock distribution)
('FOD-RIC-0001-5KG', DATE_SUB(CURDATE(), INTERVAL 7 DAY), DATE_ADD(CURDATE(), INTERVAL 358 DAY), 80, 700.00, 'SHELF_POS'),
('FOD-RIC-0001-5KG', DATE_SUB(CURDATE(), INTERVAL 7 DAY), DATE_ADD(CURDATE(), INTERVAL 358 DAY), 80, 700.00, 'SHELF_WEB'),
('PAP-STA-0002-A4W80', DATE_SUB(CURDATE(), INTERVAL 5 DAY), NULL, 200, 12.00, 'SHELF_POS'),
('PAP-STA-0002-A4W80', DATE_SUB(CURDATE(), INTERVAL 5 DAY), NULL, 150, 12.00, 'SHELF_WEB'),
('CLN-DET-0001-1L', DATE_SUB(CURDATE(), INTERVAL 3 DAY), DATE_ADD(CURDATE(), INTERVAL 727 DAY), 25, 320.00, 'SHELF_POS'),
('ELC-BAT-0001-AA4', DATE_SUB(CURDATE(), INTERVAL 2 DAY), DATE_ADD(CURDATE(), INTERVAL 1458 DAY), 30, 380.00, 'SHELF_POS'),

-- Items with different purchase dates (FIFO testing)
('FOD-VEG-0001-1KG', DATE_SUB(CURDATE(), INTERVAL 2 DAY), DATE_ADD(CURDATE(), INTERVAL 3 DAY), 30, 120.00, 'STORE'),
('FOD-VEG-0001-1KG', DATE_SUB(CURDATE(), INTERVAL 1 DAY), DATE_ADD(CURDATE(), INTERVAL 4 DAY), 25, 120.00, 'STORE'),
('FOD-DAI-0001-1L', DATE_SUB(CURDATE(), INTERVAL 1 DAY), DATE_ADD(CURDATE(), INTERVAL 6 DAY), 40, 160.00, 'STORE'),

-- Some expired items (for testing expired item handling)
('FOD-FRT-0003-1KG', DATE_SUB(CURDATE(), INTERVAL 10 DAY), DATE_SUB(CURDATE(), INTERVAL 2 DAY), 15, 240.00, 'EXPIRED'),
('FOD-DAI-0002-500ML', DATE_SUB(CURDATE(), INTERVAL 15 DAY), DATE_SUB(CURDATE(), INTERVAL 1 DAY), 8, 150.00, 'EXPIRED');

-- ============================================================================
-- 4. SAMPLE CUSTOMERS
-- ============================================================================

INSERT IGNORE INTO customers (username, email, password_hash, registration_date, is_active) VALUES 
('john_doe', 'john.doe@email.com', SHA2('password123', 256), DATE_SUB(CURDATE(), INTERVAL 30 DAY), TRUE),
('jane_smith', 'jane.smith@email.com', SHA2('securepass456', 256), DATE_SUB(CURDATE(), INTERVAL 25 DAY), TRUE),
('mike_wilson', 'mike.wilson@email.com', SHA2('mypassword789', 256), DATE_SUB(CURDATE(), INTERVAL 20 DAY), TRUE),
('sarah_brown', 'sarah.brown@email.com', SHA2('brownpass321', 256), DATE_SUB(CURDATE(), INTERVAL 15 DAY), TRUE),
('david_jones', 'david.jones@email.com', SHA2('jones2023', 256), DATE_SUB(CURDATE(), INTERVAL 10 DAY), TRUE),
('lisa_davis', 'lisa.davis@email.com', SHA2('davispass654', 256), DATE_SUB(CURDATE(), INTERVAL 8 DAY), TRUE),
('admin_user', 'admin@syos.com', SHA2('admin_password', 256), DATE_SUB(CURDATE(), INTERVAL 60 DAY), TRUE),
('test_customer', 'test@test.com', SHA2('test123', 256), DATE_SUB(CURDATE(), INTERVAL 5 DAY), TRUE);
-- ============================================================================
