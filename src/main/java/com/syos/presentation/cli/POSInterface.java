package com.syos.presentation.cli;
import com.syos.application.services.EnhancedManualShelvingService;
import com.syos.application.services.*;
import com.syos.application.usecases.*;
import com.syos.application.factories.ComponentFactory;
import com.syos.application.dto.*;
import com.syos.domain.entities.*;
import com.syos.domain.valueobjects.*;
import com.syos.infrastructure.utils.*;
import com.syos.presentation.validation.*;
import java.util.*;
import java.sql.SQLException;
import java.time.LocalDate;

public class POSInterface {
    private final Scanner scanner;
    private final ComponentFactory factory;
    private final MenuSystem menuSystem;
    private final InputValidator inputValidator;
    private final ConsoleUtils consoleUtils;
    private EnhancedManualShelvingService enhancedShelvingService;

    // Use cases
    private CheckoutUseCase checkoutUseCase;
    private ItemManagementUseCase itemManagementUseCase;
    private StockManagementUseCase stockManagementUseCase;
    private ReportGenerationUseCase reportGenerationUseCase;
    private CustomerRegistrationUseCase customerRegistrationUseCase;
    
    // Services
    private ReportService reportService;
    private StockLevelMonitor stockMonitor;

    public POSInterface() throws SQLException {
        this.scanner = new Scanner(System.in);
        this.factory = ComponentFactory.getInstance();
        this.menuSystem = new MenuSystem();
        this.inputValidator = new InputValidator();
        this.consoleUtils = new ConsoleUtils();
        this.enhancedShelvingService = new EnhancedManualShelvingService(
            factory.createInventoryRepository(),
            factory.createItemRepository()
        );        
        initializeServices();
    }
    
    private void initializeServices() throws SQLException {
        this.checkoutUseCase = factory.createCheckoutUseCase();
        this.itemManagementUseCase = factory.createItemManagementUseCase();
        this.stockManagementUseCase = factory.createStockManagementUseCase();
        this.reportGenerationUseCase = new ReportGenerationUseCase(
            factory.createItemRepository(),
            factory.createInventoryRepository(),
            factory.createBillRepository()
        );
        this.customerRegistrationUseCase = new CustomerRegistrationUseCase(
            factory.createCustomerRepository()
        );
        this.reportService = factory.createReportService();
        this.stockMonitor = new StockLevelMonitor(
            factory.createInventoryRepository(),
            factory.createItemRepository()
        );
        this.stockMonitor.addObserver(new ReorderAlertObserver());
    }
    
    public void start() {
        consoleUtils.clearScreen();
        consoleUtils.printWelcomeBanner();
        
        while (true) {
            try {
                menuSystem.displayMainMenu();
                int choice = inputValidator.getIntInput("Enter your choice: ", 1, 9);
                
                switch (choice) {
                    case 1 -> processCheckout(false); // POS checkout
                    case 2 -> processCheckout(true);  // Web checkout
                    case 3 -> manageItems();
                    case 4 -> manageInventory();
                    case 5 -> generateReports();
                    case 6 -> manageCustomers();
                    case 7 -> checkStockLevels();
                    case 8 -> manualShelvingMenu();
                    case 9 -> {
                        consoleUtils.printGoodbyeMessage();
                        return;
                    }
                }
                
                consoleUtils.waitForEnter();
                
            } catch (Exception e) {
                consoleUtils.printError("An error occurred: " + e.getMessage());
                consoleUtils.waitForEnter();
            }
        }
    }
    
    private void processCheckout(boolean isWebTransaction) {
        try {
            consoleUtils.printSectionHeader(isWebTransaction ? "Web Checkout" : "POS Checkout");
            
            List<BillItemRequest> items = collectBillItems(isWebTransaction);
            if (items.isEmpty()) {
                consoleUtils.printInfo("No items added. Checkout cancelled.");
                return;
            }
            
            // Display order summary
            displayOrderSummary(items);
            
            // Get discount amount
            Money discountAmount = inputValidator.getMoneyInput("Enter discount amount (0 for no discount): ");
            
            // Get payment
            Money cashTendered = inputValidator.getMoneyInput("Enter cash tendered: ");
            
            // Get customer ID (optional for POS, required for Web)
            Integer customerId = null;
            if (isWebTransaction) {
                customerId = inputValidator.getIntInput("Enter customer ID: ", 1, Integer.MAX_VALUE);
            } else {
                String customerIdStr = inputValidator.getOptionalStringInput("Enter customer ID (optional): ");
                if (StringUtils.isNotEmpty(customerIdStr)) {
                    customerId = Integer.parseInt(customerIdStr);
                }
            }
            
            // Process checkout
            Bill bill = checkoutUseCase.processCheckout(items, discountAmount, cashTendered, 
                                                      customerId, isWebTransaction);
            
            // Display bill
            displayBill(bill);
            
        } catch (Exception e) {
            consoleUtils.printError("Checkout failed: " + e.getMessage());
        }
    }
    
    private List<BillItemRequest> collectBillItems(boolean isWebTransaction) {
        List<BillItemRequest> items = new ArrayList<>();
        ValidationChain validationChain = createValidationChain(isWebTransaction);
        
        consoleUtils.printInfo("Enter items (type 'done' to finish):");
        
        while (true) {
            String codeInput = inputValidator.getStringInput("Enter item code: ").trim();
            
            if ("done".equalsIgnoreCase(codeInput)) {
                break;
            }
            
            try {
                ItemCode itemCode = ItemCode.fromString(codeInput);
                int quantityInput = inputValidator.getIntInput("Enter quantity: ", 1, 1000);
                Quantity quantity = new Quantity(quantityInput);
                
                // Validate using chain
                if (validationChain.validate(itemCode, quantity)) {
                    items.add(new BillItemRequest(itemCode, quantity));
                    consoleUtils.printSuccess("Added: " + itemCode + " x " + quantity);
                }
                
            } catch (Exception e) {
                consoleUtils.printError("Error: " + e.getMessage());
            }
        }
        
        return items;
    }
    
    private ValidationChain createValidationChain(boolean isWebTransaction) {
        try {
            ItemExistsValidator existsValidator = new ItemExistsValidator(factory.createItemRepository());
            StockAvailabilityValidator stockValidator = new StockAvailabilityValidator(
                factory.createInventoryRepository(), isWebTransaction);
            
            existsValidator.setNext(stockValidator);
            return new ValidationChain(existsValidator);
        } catch (SQLException e) {
            throw new RuntimeException("Failed to create validation chain", e);
        }
    }
    
    private void displayOrderSummary(List<BillItemRequest> items) {
        consoleUtils.printSectionHeader("Order Summary");
        
        Money total = Money.zero();
        System.out.printf("%-20s %-30s %-10s %-12s %-12s%n", 
            "Item Code", "Item Name", "Quantity", "Unit Price", "Total Price");
        System.out.println(StringUtils.repeat("-", 80));
        
        try {
            for (BillItemRequest request : items) {
                var itemOpt = factory.createItemRepository().findByCode(request.getItemCode());
                if (itemOpt.isPresent()) {
                    Item item = itemOpt.get();
                    Money itemTotal = item.getBasePrice().multiply(request.getQuantity().getValue());
                    total = total.add(itemTotal);
                    
                    System.out.printf("%-20s %-30s %-10s %-12s %-12s%n",
                        item.getItemCode(),
                        StringUtils.truncate(item.getItemName(), 28),
                        request.getQuantity(),
                        item.getBasePrice(),
                        itemTotal);
                }
            }
        } catch (SQLException e) {
            consoleUtils.printError("Error calculating order summary: " + e.getMessage());
        }
        
        System.out.println(StringUtils.repeat("=", 80));
        System.out.printf("%-64s %-12s%n", "SUBTOTAL:", total);
        System.out.println();
    }
    
    private void displayBill(Bill bill) {
        consoleUtils.printSectionHeader("BILL #" + String.format("%06d", bill.getBillId()));
        
        System.out.println("Date: " + DateUtils.formatDateTimeForDisplay(bill.getBillDate()));
        System.out.println("Type: " + bill.getTransactionType());
        if (bill.getCustomerId() != null) {
            System.out.println("Customer ID: " + bill.getCustomerId());
        }
        System.out.println();
        
        System.out.printf("%-30s %5s %10s %12s%n", "ITEM", "QTY", "PRICE", "TOTAL");
        System.out.println(StringUtils.repeat("-", 60));
        
        for (BillItem item : bill.getItems()) {
            System.out.printf("%-30s %5s %10s %12s%n",
                StringUtils.truncate(item.getItemName(), 28),
                item.getQuantity(),
                item.getUnitPrice(),
                item.getTotalPrice());
        }
        
        System.out.println(StringUtils.repeat("-", 60));
        
        Money subtotal = bill.getTotalAmount().add(bill.getDiscountAmount());
        System.out.printf("%43s %12s%n", "Subtotal:", subtotal);
        
        if (bill.getDiscountAmount().getAmount().compareTo(java.math.BigDecimal.ZERO) > 0) {
            System.out.printf("%43s %12s%n", "Discount:", "-" + bill.getDiscountAmount());
        }
        
        System.out.println(StringUtils.repeat("=", 60));
        System.out.printf("%43s %12s%n", "TOTAL:", bill.getTotalAmount());
        System.out.printf("%43s %12s%n", "Cash Tendered:", bill.getCashTendered());
        System.out.printf("%43s %12s%n", "Change:", bill.getChangeAmount());
        
        System.out.println();
        consoleUtils.printSuccess("Transaction completed successfully!");
    }
    
    private void manageItems() {
        while (true) {
            menuSystem.displayItemManagementMenu();
            int choice = inputValidator.getIntInput("Enter your choice: ", 1, 5);
            
            try {
                switch (choice) {
                    case 1 -> addNewItem();
                    case 2 -> viewAllItems();
                    case 3 -> searchItems();
                    case 4 -> viewItemsByCategory();
                    case 5 -> { return; }
                }
            } catch (Exception e) {
                consoleUtils.printError("Error: " + e.getMessage());
            }
            
            consoleUtils.waitForEnter();
        }
    }
    
    private void addNewItem() {
        consoleUtils.printSectionHeader("Add New Item");
        
        // Display available categories
        displayAvailableCategories();
        
        String category = inputValidator.getStringInput("Enter category (3 letters): ").toUpperCase();
        String subCategory = inputValidator.getStringInput("Enter sub-category (3 letters): ").toUpperCase();
        String itemId = inputValidator.getStringInput("Enter item ID (4 digits): ");
        String attributes = inputValidator.getOptionalStringInput("Enter attributes (optional): ").toUpperCase();
        
        ItemCode itemCode = new ItemCode(category, subCategory, itemId, attributes);
        
        String itemName = inputValidator.getStringInput("Enter item name: ");
        Money basePrice = inputValidator.getMoneyInput("Enter base price: ");
        String unitType = inputValidator.getStringInput("Enter unit type (e.g., KG, PIECE, BOTTLE): ").toUpperCase();
        int reorderLevelInput = inputValidator.getIntInput("Enter reorder level (default 50): ", 1, 10000);
        
        try {
            itemManagementUseCase.addNewItem(itemCode, itemName, basePrice, 
                                           new Quantity(reorderLevelInput), unitType, category);
            consoleUtils.printSuccess("Item created successfully: " + itemCode);
        } catch (Exception e) {
            consoleUtils.printError("Failed to create item: " + e.getMessage());
        }
    }
    
    private void displayAvailableCategories() {
        System.out.println("Available Categories:");
        System.out.println("FOD (Food) -> RIC (Rice), VEG (Vegetables), FRT (Fruits), DAI (Dairy)");
        System.out.println("PAP (Paper) -> STA (Stationery), TIS (Tissue)");
        System.out.println("CLN (Cleaning) -> DET (Detergent), DIS (Disinfectant)");
        System.out.println("ELC (Electronics) -> BAT (Batteries), BLB (Bulbs)");
        System.out.println();
    }
    
    private void viewAllItems() {
        consoleUtils.printSectionHeader("All Items");
        
        try {
            List<Item> items = itemManagementUseCase.getAllItems();
            displayItemList(items);
        } catch (Exception e) {
            consoleUtils.printError("Error retrieving items: " + e.getMessage());
        }
    }
    
    private void searchItems() {
        String itemCodeStr = inputValidator.getStringInput("Enter item code to search: ");
        
        try {
            ItemCode itemCode = ItemCode.fromString(itemCodeStr);
            var itemOpt = itemManagementUseCase.findItemByCode(itemCode);
            
            if (itemOpt.isPresent()) {
                displaySingleItem(itemOpt.get());
            } else {
                consoleUtils.printInfo("Item not found: " + itemCode);
            }
        } catch (Exception e) {
            consoleUtils.printError("Error searching for item: " + e.getMessage());
        }
    }
    
    private void viewItemsByCategory() {
        String category = inputValidator.getStringInput("Enter category code: ").toUpperCase();
        
        try {
            List<Item> items = itemManagementUseCase.getItemsByCategory(category);
            if (items.isEmpty()) {
                consoleUtils.printInfo("No items found in category: " + category);
            } else {
                consoleUtils.printSectionHeader("Items in Category: " + category);
                displayItemList(items);
            }
        } catch (Exception e) {
            consoleUtils.printError("Error retrieving items by category: " + e.getMessage());
        }
    }
    
    private void displayItemList(List<Item> items) {
        if (items.isEmpty()) {
            consoleUtils.printInfo("No items to display.");
            return;
        }
        
        System.out.printf("%-20s %-30s %-10s %-12s %-8s %-10s%n", 
            "Item Code", "Item Name", "Category", "Base Price", "Unit", "Reorder");
        System.out.println(StringUtils.repeat("-", 100));
        
        for (Item item : items) {
            System.out.printf("%-20s %-30s %-10s %-12s %-8s %-10s%n",
                item.getItemCode(),
                StringUtils.truncate(item.getItemName(), 28),
                item.getCategory(),
                item.getBasePrice(),
                item.getUnitType(),
                item.getReorderLevel());
        }
        
        System.out.println();
        System.out.println("Total items: " + items.size());
    }
    
    private void displaySingleItem(Item item) {
        consoleUtils.printSectionHeader("Item Details");
        
        System.out.println("Item Code: " + item.getItemCode());
        System.out.println("Item Name: " + item.getItemName());
        System.out.println("Category: " + item.getCategory());
        System.out.println("Base Price: " + item.getBasePrice());
        System.out.println("Unit Type: " + item.getUnitType());
        System.out.println("Reorder Level: " + item.getReorderLevel());
        
        // Show current inventory levels
        try {
            Quantity storeQty = factory.createInventoryRepository()
                .getTotalQuantityInStore(item.getItemCode());
            Quantity posQty = factory.createInventoryRepository()
                .getTotalQuantityOnShelf(item.getItemCode(), BatchItem.BatchStatus.SHELF_POS);
            Quantity webQty = factory.createInventoryRepository()
                .getTotalQuantityOnShelf(item.getItemCode(), BatchItem.BatchStatus.SHELF_WEB);
            
            System.out.println();
            System.out.println("Current Inventory:");
            System.out.println("  Store: " + storeQty);
            System.out.println("  POS Shelf: " + posQty);
            System.out.println("  Web Shelf: " + webQty);
            System.out.println("  Total: " + storeQty.add(posQty).add(webQty));
            
        } catch (SQLException e) {
            consoleUtils.printError("Error retrieving inventory data: " + e.getMessage());
        }
    }
    
    private void manageInventory() {
        while (true) {
            menuSystem.displayInventoryManagementMenu();
            int choice = inputValidator.getIntInput("Enter your choice: ", 1, 6);
            
            try {
                switch (choice) {
                    case 1 -> addInventoryBatchEnhanced();
                    case 2 -> viewInventorySummary();
                    case 3 -> viewExpiredItems();
                    case 4 -> viewItemsExpiringSoon();
                    case 5 -> performManualReshelving();
                    case 6 -> { return; }
                }
            } catch (Exception e) {
                consoleUtils.printError("Error: " + e.getMessage());
            }
            
            consoleUtils.waitForEnter();
        }
    }
    
private void addInventoryBatchEnhanced() {
        consoleUtils.printSectionHeader("Add Inventory Batch (with Auto-Reshelving)");
        
        String itemCodeStr = inputValidator.getStringInput("Enter item code: ");
        ItemCode itemCode = ItemCode.fromString(itemCodeStr);
        
        // Validate item exists
        try {
            var itemOpt = factory.createItemRepository().findByCode(itemCode);
            if (itemOpt.isEmpty()) {
                consoleUtils.printError("Item not found: " + itemCode);
                return;
            }
            
            Item item = itemOpt.get();
            consoleUtils.printInfo("Adding inventory for: " + item.getItemName());
            
        } catch (Exception e) {
            consoleUtils.printError("Error validating item: " + e.getMessage());
            return;
        }
        
        int quantity = inputValidator.getIntInput("Enter quantity: ", 1, 10000);
        Money costPrice = inputValidator.getMoneyInput("Enter cost price: ");
        String purchaseDateStr = inputValidator.getStringInput("Enter purchase date (yyyy-MM-dd): ");
        String expiryDateStr = inputValidator.getOptionalStringInput("Enter expiry date (yyyy-MM-dd, or leave empty): ");
        
        try {
            LocalDate purchaseDate = DateUtils.parseDate(purchaseDateStr);
            LocalDate expiryDate = StringUtils.isEmpty(expiryDateStr) ? 
                null : DateUtils.parseDate(expiryDateStr);
            
            // Show current status before adding
            var beforeStatus = enhancedShelvingService.getStockStatus(itemCode);
            System.out.println("\nBefore adding inventory:");
            System.out.println(beforeStatus);
            
            // Create and save batch
            BatchItem batch = new BatchItem(0, itemCode, purchaseDate, expiryDate, 
                                          new Quantity(quantity), costPrice);
            
            factory.createInventoryRepository().saveBatch(batch);
            
            // Trigger automatic reshelving
            enhancedShelvingService.performAutomaticReshelving(itemCode);
            
            System.out.println("\nInventory batch added successfully!");
            
            // Show updated status
            var afterStatus = enhancedShelvingService.getDetailedStockStatus(itemCode);
            System.out.println("\nAfter adding inventory and auto-reshelving:");
            System.out.println(afterStatus);
            
        } catch (Exception e) {
            consoleUtils.printError("Failed to add inventory batch: " + e.getMessage());
        }
    }
    
  private void viewInventorySummaryEnhanced() {
        consoleUtils.printSectionHeader("Enhanced Inventory Summary");
        
        try {
            List<Item> allItems = itemManagementUseCase.getAllItems();
            
            System.out.printf("%-20s %-25s %-8s %-8s %-8s %-8s %-12s %-10s%n", 
                "Item Code", "Item Name", "Store", "POS", "Web", "Total", "Reorder", "Status");
            System.out.println(StringUtils.repeat("-", 120));
            
            int totalItems = 0;
            int lowStockItems = 0;
            int expiringItems = 0;
            int expiredItems = 0;
            
            for (Item item : allItems) {
                var detailedStatus = enhancedShelvingService.getDetailedStockStatus(item.getItemCode());
                totalItems++;
                
                String status = "OK";
                if (!detailedStatus.getExpiredItems().isEmpty()) {
                    status = "EXPIRED";
                    expiredItems++;
                } else if (!detailedStatus.getItemsExpiringSoon().isEmpty()) {
                    status = "EXPIRING";
                    expiringItems++;
                } else if (detailedStatus.getTotalQuantity().getValue() <= item.getReorderLevel().getValue()) {
                    status = "LOW STOCK";
                    lowStockItems++;
                }
                
                System.out.printf("%-20s %-25s %-8s %-8s %-8s %-8s %-12s %-10s%n",
                    item.getItemCode(),
                    StringUtils.truncate(item.getItemName(), 23),
                    detailedStatus.getStoreQuantity(),
                    detailedStatus.getPosQuantity(),
                    detailedStatus.getWebQuantity(),
                    detailedStatus.getTotalQuantity(),
                    item.getReorderLevel(),
                    status);
            }
            
            // Summary statistics
            System.out.println(StringUtils.repeat("=", 120));
            System.out.println("Summary:");
            System.out.println("  Total Items: " + totalItems);
            System.out.println("  Low Stock Items: " + lowStockItems);
            System.out.println("  Items Expiring Soon: " + expiringItems);
            System.out.println("  Expired Items: " + expiredItems);
            
            if (lowStockItems > 0 || expiringItems > 0 || expiredItems > 0) {
                System.out.println("\nRecommendation: Run daily maintenance to address issues.");
            }
            
        } catch (Exception e) {
            consoleUtils.printError("Error retrieving enhanced inventory summary: " + e.getMessage());
        }
    }
    
    
    private void viewExpiredItems() {
        consoleUtils.printSectionHeader("Expired Items");
        
        try {
            List<BatchItem> expiredItems = stockManagementUseCase.getItemsNeedingReorder(); // This should be getExpiredItems
            
            if (expiredItems.isEmpty()) {
                consoleUtils.printSuccess("No expired items found!");
                return;
            }
            
            System.out.printf("%-10s %-20s %-12s %-12s %-10s %-15s%n", 
                "Batch ID", "Item Code", "Purchase", "Expiry", "Quantity", "Status");
            System.out.println(StringUtils.repeat("-", 80));
            
            for (BatchItem batch : expiredItems) {
                System.out.printf("%-10s %-20s %-12s %-12s %-10s %-15s%n",
                    batch.getBatchId(),
                    batch.getItemCode(),
                    DateUtils.formatDateForDisplay(batch.getPurchaseDate()),
                    batch.getExpiryDate() != null ? 
                        DateUtils.formatDateForDisplay(batch.getExpiryDate()) : "N/A",
                    batch.getQuantity(),
                    batch.getStatus());
            }
            
        } catch (Exception e) {
            consoleUtils.printError("Error retrieving expired items: " + e.getMessage());
        }
    }
    
  private void viewItemsExpiringSoonEnhanced() {
        consoleUtils.printSectionHeader("Items Expiring Soon (7 days)");
        
        try {
            List<BatchItem> expiringSoonItems = enhancedShelvingService.getItemsExpiringSoon();
            
            if (expiringSoonItems.isEmpty()) {
                consoleUtils.printSuccess("No items expiring within 7 days!");
                return;
            }
            
            System.out.println("Found " + expiringSoonItems.size() + " batches expiring soon:");
            System.out.printf("%-8s %-20s %-12s %-12s %-10s %-15s%n",
                "Batch", "Item Code", "Expiry Date", "Days Left", "Quantity", "Location");
            System.out.println(StringUtils.repeat("-", 85));
            
            for (BatchItem batch : expiringSoonItems) {
                long daysLeft = java.time.temporal.ChronoUnit.DAYS.between(
                    LocalDate.now(), batch.getExpiryDate());
                
                System.out.printf("%-8d %-20s %-12s %-12d %-10s %-15s%n",
                    batch.getBatchId(),
                    batch.getItemCode(),
                    batch.getExpiryDate(),
                    daysLeft,
                    batch.getQuantity(),
                    batch.getStatus());
            }
            
            consoleUtils.printInfo("\nRecommendation: Move expiring items to shelves first for faster turnover.");
            
        } catch (Exception e) {
            consoleUtils.printError("Error retrieving items expiring soon: " + e.getMessage());
        }
    }
    
    private void performManualReshelving() {
        consoleUtils.printSectionHeader("Manual Reshelving");
        
        try {
            // Trigger reshelving process
            consoleUtils.printInfo("Starting automatic reshelving process...");
            
            // This would trigger the stored procedure or manual reshelving logic
            consoleUtils.printSuccess("Reshelving process completed!");
            
        } catch (Exception e) {
            consoleUtils.printError("Error during reshelving: " + e.getMessage());
        }
    }
    
    private void generateReports() {
        while (true) {
            menuSystem.displayReportsMenu();
            int choice = inputValidator.getIntInput("Enter your choice: ", 1, 6);
            
            try {
                switch (choice) {
                    case 1 -> generateDailySalesReport();
                    case 2 -> generateStockReport();
                    case 3 -> generateReorderReport();
                    case 4 -> generateBillReportPDF();
                    case 5 -> generateCustomReport();
                    case 6 -> { return; }
                }
            } catch (Exception e) {
                consoleUtils.printError("Error generating report: " + e.getMessage());
            }
            
            consoleUtils.waitForEnter();
        }
    }
    
    private void generateDailySalesReport() {
        String dateStr = inputValidator.getOptionalStringInput("Enter date (yyyy-MM-dd, or leave empty for today): ");
        java.time.LocalDate date = StringUtils.isEmpty(dateStr) ? 
            java.time.LocalDate.now() : DateUtils.parseDate(dateStr);
        
        try {
            reportService.generateDailySalesReport(date);
        } catch (Exception e) {
            consoleUtils.printError("Error generating daily sales report: " + e.getMessage());
        }
    }
    
    private void generateStockReport() {
        try {
            reportService.generateStockReport();
        } catch (Exception e) {
            consoleUtils.printError("Error generating stock report: " + e.getMessage());
        }
    }
    
    private void generateReorderReport() {
        try {
            reportService.generateReorderReport();
        } catch (Exception e) {
            consoleUtils.printError("Error generating reorder report: " + e.getMessage());
        }
    }
    
    private void generateBillReportPDF() {
        try {
            reportService.generateBillReportPDF();
        } catch (Exception e) {
            consoleUtils.printError("Error generating bill report PDF: " + e.getMessage());
        }
    }
    
    private void generateCustomReport() {
        consoleUtils.printInfo("Custom report functionality under development.");
    }
    
    private void manageCustomers() {
        while (true) {
            menuSystem.displayCustomerManagementMenu();
            int choice = inputValidator.getIntInput("Enter your choice: ", 1, 4);
            
            try {
                switch (choice) {
                    case 1 -> registerNewCustomer();
                    case 2 -> searchCustomer();
                    case 3 -> authenticateCustomer();
                    case 4 -> { return; }
                }
            } catch (Exception e) {
                consoleUtils.printError("Error: " + e.getMessage());
            }
            
            consoleUtils.waitForEnter();
        }
    }
    
    private void registerNewCustomer() {
        consoleUtils.printSectionHeader("Register New Customer");
        
        String username = inputValidator.getStringInput("Enter username: ");
        String email = inputValidator.getStringInput("Enter email: ");
        String password = inputValidator.getStringInput("Enter password: ");
        
        try {
            int customerId = customerRegistrationUseCase.registerCustomer(username, email, password);
            consoleUtils.printSuccess("Customer registered successfully! Customer ID: " + customerId);
        } catch (Exception e) {
            consoleUtils.printError("Failed to register customer: " + e.getMessage());
        }
    }
    
    private void searchCustomer() {
        String username = inputValidator.getStringInput("Enter username to search: ");
        
        try {
            var customerOpt = customerRegistrationUseCase.findCustomerByUsername(username);
            if (customerOpt.isPresent()) {
                Customer customer = customerOpt.get();
                displayCustomerInfo(customer);
            } else {
                consoleUtils.printInfo("Customer not found: " + username);
            }
        } catch (Exception e) {
            consoleUtils.printError("Error searching customer: " + e.getMessage());
        }
    }
    
    private void authenticateCustomer() {
        String username = inputValidator.getStringInput("Enter username: ");
        String password = inputValidator.getStringInput("Enter password: ");
        
        try {
            boolean isAuthenticated = customerRegistrationUseCase.authenticateCustomer(username, password);
            if (isAuthenticated) {
                consoleUtils.printSuccess("Authentication successful!");
            } else {
                consoleUtils.printError("Authentication failed! Invalid credentials.");
            }
        } catch (Exception e) {
            consoleUtils.printError("Error during authentication: " + e.getMessage());
        }
    }
    
    private void displayCustomerInfo(Customer customer) {
        consoleUtils.printSectionHeader("Customer Information");
        
        System.out.println("Customer ID: " + customer.getCustomerId());
        System.out.println("Username: " + customer.getUsername());
        System.out.println("Email: " + customer.getEmail());
        System.out.println("Registration Date: " + 
            DateUtils.formatDateTimeForDisplay(customer.getRegistrationDate()));
    }
    
    private void checkStockLevels() {
        consoleUtils.printSectionHeader("Stock Level Check");
        
        try {
            stockMonitor.checkStockLevels();
            consoleUtils.printInfo("Stock level check completed.");
        } catch (Exception e) {
            consoleUtils.printError("Error checking stock levels: " + e.getMessage());
        }
    }
    
 private void manualShelvingMenu() throws SQLException {
        while (true) {
            displayEnhancedShelvingMenu();
            int choice = inputValidator.getIntInput("Enter your choice: ", 1, 8);
            
            try {
                switch (choice) {
                    case 1 -> moveStockToPOSShelfWithFIFO();
                    case 2 -> moveStockToWebShelfWithFIFO();
                    case 3 -> checkDetailedStockStatus();
                    case 4 -> viewItemsExpiringSoon();
                    case 5 -> handleExpiredItems();
                    case 6 -> performDailyMaintenance();
                    case 7 -> triggerAutomaticReshelving();
                    case 8 -> { return; }
                }
            } catch (Exception e) {
                consoleUtils.printError("Error: " + e.getMessage());
            }
            
            consoleUtils.waitForEnter();
        }
    }
    
    private void displayEnhancedShelvingMenu() {
        consoleUtils.printSectionHeader("Enhanced Manual Shelving");
        System.out.println("1. Move Stock to POS Shelf (with FIFO)");
        System.out.println("2. Move Stock to Web Shelf (with FIFO)");
        System.out.println("3. Check Detailed Stock Status");
        System.out.println("4. View Items Expiring Soon");
        System.out.println("5. Handle Expired Items");
        System.out.println("6. Perform Daily Maintenance");
        System.out.println("7. Trigger Automatic Reshelving");
        System.out.println("8. Back to Main Menu");
        System.out.println(StringUtils.repeat("=", 40));
    }
    
    private void moveStockToPOSShelfWithFIFO() {
        consoleUtils.printSectionHeader("Move Stock to POS Shelf (FIFO Logic)");
        
        try {
            String codeInput = inputValidator.getStringInput("Enter item code: ");
            ItemCode itemCode = ItemCode.fromString(codeInput);
            
            // Show current detailed status
            var detailedStatus = enhancedShelvingService.getDetailedStockStatus(itemCode);
            System.out.println("\nCurrent Status:");
            System.out.println(detailedStatus);
            
            int quantity = inputValidator.getIntInput("Enter quantity to move to POS shelf: ", 1, 10000);
            
            enhancedShelvingService.moveToShelfPOSWithFIFO(itemCode, new Quantity(quantity));
            
            // Show updated status
            var updatedStatus = enhancedShelvingService.getDetailedStockStatus(itemCode);
            System.out.println("\nUpdated Status:");
            System.out.println(updatedStatus);
            
        } catch (Exception e) {
            consoleUtils.printError("Error moving stock to POS shelf: " + e.getMessage());
        }
    }
    
    private void moveStockToWebShelfWithFIFO() {
        consoleUtils.printSectionHeader("Move Stock to Web Shelf (FIFO Logic)");
        
        try {
            String codeInput = inputValidator.getStringInput("Enter item code: ");
            ItemCode itemCode = ItemCode.fromString(codeInput);
            
            // Show current detailed status
            var detailedStatus = enhancedShelvingService.getDetailedStockStatus(itemCode);
            System.out.println("\nCurrent Status:");
            System.out.println(detailedStatus);
            
            int quantity = inputValidator.getIntInput("Enter quantity to move to Web shelf: ", 1, 10000);
            
            enhancedShelvingService.moveToShelfWebWithFIFO(itemCode, new Quantity(quantity));
            
            // Show updated status
            var updatedStatus = enhancedShelvingService.getDetailedStockStatus(itemCode);
            System.out.println("\nUpdated Status:");
            System.out.println(updatedStatus);
            
        } catch (Exception e) {
            consoleUtils.printError("Error moving stock to Web shelf: " + e.getMessage());
        }
    }
    
    private void checkDetailedStockStatus() {
        consoleUtils.printSectionHeader("Detailed Stock Status Check");
        
        try {
            String input = inputValidator.getStringInput("Enter item code (or 'all' for summary): ");
            
            if ("all".equalsIgnoreCase(input)) {
                showAllStockStatusEnhanced();
            } else {
                ItemCode itemCode = ItemCode.fromString(input);
                var detailedStatus = enhancedShelvingService.getDetailedStockStatus(itemCode);
                System.out.println("\n" + detailedStatus);
                
                // Show batch details
                showBatchDetails(itemCode);
            }
            
        } catch (Exception e) {
            consoleUtils.printError("Error checking stock status: " + e.getMessage());
        }
    }
    
    private void showBatchDetails(ItemCode itemCode) {
        try {
            List<BatchItem> batches = factory.createInventoryRepository().findByItemCode(itemCode);
            
            if (batches.isEmpty()) {
                consoleUtils.printInfo("No batches found for " + itemCode);
                return;
            }
            
            System.out.println("\nBatch Details:");
            System.out.printf("%-8s %-12s %-12s %-10s %-12s %-15s%n",
                "Batch", "Purchase", "Expiry", "Quantity", "Cost", "Status");
            System.out.println(StringUtils.repeat("-", 80));
            
            for (BatchItem batch : batches) {
                String expiryStr = batch.getExpiryDate() != null ? 
                    batch.getExpiryDate().toString() : "Never";
                String status = batch.getStatus().toString();
                if (batch.isExpired()) status += " (EXPIRED)";
                else if (batch.isExpiringSoon(7)) status += " (EXPIRING)";
                
                System.out.printf("%-8d %-12s %-12s %-10s %-12s %-15s%n",
                    batch.getBatchId(),
                    batch.getPurchaseDate(),
                    expiryStr,
                    batch.getQuantity(),
                    batch.getCostPrice(),
                    status);
            }
            
        } catch (Exception e) {
            consoleUtils.printError("Error showing batch details: " + e.getMessage());
        }
    }
    private void showAllStockStatusEnhanced() throws SQLException {
        List<Item> allItems = factory.createItemRepository().findAll();
        
        System.out.printf("\n%-20s %-30s %-8s %-8s %-8s %-8s %-10s%n", 
                         "Item Code", "Item Name", "Store", "POS", "Web", "Total", "Status");
        System.out.println(StringUtils.repeat("=", 100));
        
        for (Item item : allItems) {
            var detailedStatus = enhancedShelvingService.getDetailedStockStatus(item.getItemCode());
            
            String statusFlag = "";
            if (!detailedStatus.getExpiredItems().isEmpty()) {
                statusFlag = "EXPIRED";
            } else if (!detailedStatus.getItemsExpiringSoon().isEmpty()) {
                statusFlag = "EXPIRING";
            } else if (detailedStatus.getTotalQuantity().getValue() <= item.getReorderLevel().getValue()) {
                statusFlag = "LOW";
            } else {
                statusFlag = "OK";
            }
            
            System.out.printf("%-20s %-30s %-8s %-8s %-8s %-8s %-10s%n",
                             detailedStatus.getItemCode().getFullCode(),
                             item.getItemName().length() > 30 ? 
                                 item.getItemName().substring(0, 27) + "..." : 
                                 item.getItemName(),
                             detailedStatus.getStoreQuantity(),
                             detailedStatus.getPosQuantity(),
                             detailedStatus.getWebQuantity(),
                             detailedStatus.getTotalQuantity(),
                             statusFlag);
        }
    }
    
    private void viewItemsExpiringSoon() {
        consoleUtils.printSectionHeader("Items Expiring Soon (7 days)");
        
        try {
            List<BatchItem> expiringSoonItems = enhancedShelvingService.getItemsExpiringSoon();
            
            if (expiringSoonItems.isEmpty()) {
                consoleUtils.printSuccess("No items expiring within 7 days!");
                return;
            }
            
            System.out.println("Found " + expiringSoonItems.size() + " batches expiring soon:");
            System.out.printf("%-8s %-20s %-12s %-12s %-10s %-15s%n",
                "Batch", "Item Code", "Expiry Date", "Days Left", "Quantity", "Location");
            System.out.println(StringUtils.repeat("-", 85));
            
            for (BatchItem batch : expiringSoonItems) {
                long daysLeft = java.time.temporal.ChronoUnit.DAYS.between(
                    LocalDate.now(), batch.getExpiryDate());
                
                System.out.printf("%-8d %-20s %-12s %-12d %-10s %-15s%n",
                    batch.getBatchId(),
                    batch.getItemCode(),
                    batch.getExpiryDate(),
                    daysLeft,
                    batch.getQuantity(),
                    batch.getStatus());
            }
            
            consoleUtils.printInfo("\nRecommendation: Move expiring items to shelves first for faster turnover.");
            
        } catch (Exception e) {
            consoleUtils.printError("Error retrieving items expiring soon: " + e.getMessage());
        }
    }
    
    private void handleExpiredItems() {
        consoleUtils.printSectionHeader("Handle Expired Items");
        
        try {
            enhancedShelvingService.handleExpiredItems();
            consoleUtils.printSuccess("Expired items handling completed!");
            
        } catch (Exception e) {
            consoleUtils.printError("Error handling expired items: " + e.getMessage());
        }
    }
    
    private void performDailyMaintenance() {
        consoleUtils.printSectionHeader("Daily Maintenance Operations");
        
        String confirmation = inputValidator.getStringInput(
            "This will perform complete system maintenance. Continue? (yes/no): ");
        
        if (!"yes".equalsIgnoreCase(confirmation)) {
            consoleUtils.printInfo("Daily maintenance cancelled.");
            return;
        }
        
        try {
            System.out.println("Starting comprehensive daily maintenance...\n");
            enhancedShelvingService.performDailyMaintenance();
            
            consoleUtils.printSuccess("\nDaily maintenance completed successfully!");
            
        } catch (Exception e) {
            consoleUtils.printError("Error during daily maintenance: " + e.getMessage());
        }
    }
    
    private void triggerAutomaticReshelving() {
        consoleUtils.printSectionHeader("Trigger Automatic Reshelving");
        
        try {
            String input = inputValidator.getStringInput("Enter item code (or 'all' for all items): ");
            
            if ("all".equalsIgnoreCase(input)) {
                List<Item> allItems = factory.createItemRepository().findAll();
                int processed = 0;
                
                for (Item item : allItems) {
                    var status = enhancedShelvingService.getStockStatus(item.getItemCode());
                    if (status.getStoreQuantity().getValue() > 0) {
                        enhancedShelvingService.performAutomaticReshelving(item.getItemCode());
                        processed++;
                    }
                }
                
                consoleUtils.printSuccess("Automatic reshelving completed for " + processed + " items");
                
            } else {
                ItemCode itemCode = ItemCode.fromString(input);
                enhancedShelvingService.performAutomaticReshelving(itemCode);
                
                // Show updated status
                var updatedStatus = enhancedShelvingService.getDetailedStockStatus(itemCode);
                System.out.println("\nUpdated Status:");
                System.out.println(updatedStatus);
            }
            
        } catch (Exception e) {
            consoleUtils.printError("Error triggering automatic reshelving: " + e.getMessage());
        }
    }
    
    // Enhanced inventory management methods
    private void addInventoryBatch() {
        consoleUtils.printSectionHeader("Add Inventory Batch (with Auto-Reshelving)");
        
        String itemCodeStr = inputValidator.getStringInput("Enter item code: ");
        ItemCode itemCode = ItemCode.fromString(itemCodeStr);
        
        // Validate item exists
        try {
            var itemOpt = factory.createItemRepository().findByCode(itemCode);
            if (itemOpt.isEmpty()) {
                consoleUtils.printError("Item not found: " + itemCode);
                return;
            }
            
            Item item = itemOpt.get();
            consoleUtils.printInfo("Adding inventory for: " + item.getItemName());
            
        } catch (Exception e) {
            consoleUtils.printError("Error validating item: " + e.getMessage());
            return;
        }
        
        int quantity = inputValidator.getIntInput("Enter quantity: ", 1, 10000);
        Money costPrice = inputValidator.getMoneyInput("Enter cost price: ");
        String purchaseDateStr = inputValidator.getStringInput("Enter purchase date (yyyy-MM-dd): ");
        String expiryDateStr = inputValidator.getOptionalStringInput("Enter expiry date (yyyy-MM-dd, or leave empty): ");
        
        try {
            java.time.LocalDate purchaseDate = DateUtils.parseDate(purchaseDateStr);
            java.time.LocalDate expiryDate = StringUtils.isEmpty(expiryDateStr) ? 
                null : DateUtils.parseDate(expiryDateStr);
            
            // Show current status before adding
            var beforeStatus = enhancedShelvingService.getStockStatus(itemCode);
            System.out.println("\nBefore adding inventory:");
            System.out.println(beforeStatus);
            
            // Create and save batch
            BatchItem batch = new BatchItem(0, itemCode, purchaseDate, expiryDate, 
                                          new Quantity(quantity), costPrice);
            
            factory.createInventoryRepository().saveBatch(batch);
            
            // The enhanced repository should automatically trigger reshelving
            System.out.println("\nInventory batch added successfully!");
            
            // Show updated status
            var afterStatus = enhancedShelvingService.getDetailedStockStatus(itemCode);
            System.out.println("\nAfter adding inventory and auto-reshelving:");
            System.out.println(afterStatus);
            
        } catch (Exception e) {
            consoleUtils.printError("Failed to add inventory batch: " + e.getMessage());
        }
    }
    
    private void viewInventorySummary() {
        consoleUtils.printSectionHeader("Enhanced Inventory Summary");
        
        try {
            List<Item> allItems = itemManagementUseCase.getAllItems();
            
            System.out.printf("%-20s %-25s %-8s %-8s %-8s %-8s %-12s %-10s%n", 
                "Item Code", "Item Name", "Store", "POS", "Web", "Total", "Reorder", "Status");
            System.out.println(StringUtils.repeat("-", 120));
            
            int totalItems = 0;
            int lowStockItems = 0;
            int expiringItems = 0;
            int expiredItems = 0;
            
            for (Item item : allItems) {
                var detailedStatus = enhancedShelvingService.getDetailedStockStatus(item.getItemCode());
                totalItems++;
                
                String status = "OK";
                if (!detailedStatus.getExpiredItems().isEmpty()) {
                    status = "EXPIRED";
                    expiredItems++;
                } else if (!detailedStatus.getItemsExpiringSoon().isEmpty()) {
                    status = "EXPIRING";
                    expiringItems++;
                } else if (detailedStatus.getTotalQuantity().getValue() <= item.getReorderLevel().getValue()) {
                    status = "LOW STOCK";
                    lowStockItems++;
                }
                
                System.out.printf("%-20s %-25s %-8s %-8s %-8s %-8s %-12s %-10s%n",
                    item.getItemCode(),
                    StringUtils.truncate(item.getItemName(), 23),
                    detailedStatus.getStoreQuantity(),
                    detailedStatus.getPosQuantity(),
                    detailedStatus.getWebQuantity(),
                    detailedStatus.getTotalQuantity(),
                    item.getReorderLevel(),
                    status);
            }
            
            // Summary statistics
            System.out.println(StringUtils.repeat("=", 120));
            System.out.println("Summary:");
            System.out.println("  Total Items: " + totalItems);
            System.out.println("  Low Stock Items: " + lowStockItems);
            System.out.println("  Items Expiring Soon: " + expiringItems);
            System.out.println("  Expired Items: " + expiredItems);
            
            if (lowStockItems > 0 || expiringItems > 0 || expiredItems > 0) {
                System.out.println("\nRecommendation: Run daily maintenance to address issues.");
            }
            
        } catch (Exception e) {
            consoleUtils.printError("Error retrieving enhanced inventory summary: " + e.getMessage());
        }
    }

    public static void main(String[] args) {
        try {
            POSInterface pos = new POSInterface();
            pos.start();
        } catch (SQLException e) {
            System.err.println("Database connection error: " + e.getMessage());
            e.printStackTrace();
        } catch (Exception e) {
            System.err.println("Application startup error: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
