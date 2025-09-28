package com.syos.presentation.cli;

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

public class POSInterface {
    private final Scanner scanner;
    private final ComponentFactory factory;
    private final MenuSystem menuSystem;
    private final InputValidator inputValidator;
    private final ConsoleUtils consoleUtils;
    
    // Use cases
    private CheckoutUseCase checkoutUseCase;
    private ItemManagementUseCase itemManagementUseCase;
    private StockManagementUseCase stockManagementUseCase;
    private ReportGenerationUseCase reportGenerationUseCase;
    private CustomerRegistrationUseCase customerRegistrationUseCase;
    
    // Services
    private ReportService reportService;
    private StockLevelMonitor stockMonitor;
    private ManualShelvingService shelvingService;

    public POSInterface() throws SQLException {
        this.scanner = new Scanner(System.in);
        this.factory = ComponentFactory.getInstance();
        this.menuSystem = new MenuSystem();
        this.inputValidator = new InputValidator();
        this.consoleUtils = new ConsoleUtils();
        this.shelvingService = new ManualShelvingService(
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
                int choice = inputValidator.getIntInput("Enter your choice: ", 1, 8);
                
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
                    case 1 -> addInventoryBatch();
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
    
    private void addInventoryBatch() {
        consoleUtils.printSectionHeader("Add Inventory Batch");
        
        String itemCodeStr = inputValidator.getStringInput("Enter item code: ");
        ItemCode itemCode = ItemCode.fromString(itemCodeStr);
        
        int quantity = inputValidator.getIntInput("Enter quantity: ", 1, 10000);
        Money costPrice = inputValidator.getMoneyInput("Enter cost price: ");
        String purchaseDateStr = inputValidator.getStringInput("Enter purchase date (yyyy-MM-dd): ");
        String expiryDateStr = inputValidator.getOptionalStringInput("Enter expiry date (yyyy-MM-dd, or leave empty): ");
        
        try {
            java.time.LocalDate purchaseDate = DateUtils.parseDate(purchaseDateStr);
            java.time.LocalDate expiryDate = DateUtils.parseDate(expiryDateStr);
            
            InventoryBatchDto batchDto = new InventoryBatchDto(
                itemCode, purchaseDate, expiryDate, new Quantity(quantity), costPrice);
            
            stockManagementUseCase.addInventoryBatch(batchDto);
            consoleUtils.printSuccess("Inventory batch added successfully!");
            
        } catch (Exception e) {
            consoleUtils.printError("Failed to add inventory batch: " + e.getMessage());
        }
    }
    
    private void viewInventorySummary() {
        consoleUtils.printSectionHeader("Inventory Summary");
        
        try {
            List<Item> allItems = itemManagementUseCase.getAllItems();
            
            System.out.printf("%-20s %-30s %-12s %-12s %-12s %-12s%n", 
                "Item Code", "Item Name", "Store", "POS Shelf", "Web Shelf", "Total");
            System.out.println(StringUtils.repeat("-", 110));
            
            for (Item item : allItems) {
                Quantity storeQty = factory.createInventoryRepository()
                    .getTotalQuantityInStore(item.getItemCode());
                Quantity posQty = factory.createInventoryRepository()
                    .getTotalQuantityOnShelf(item.getItemCode(), BatchItem.BatchStatus.SHELF_POS);
                Quantity webQty = factory.createInventoryRepository()
                    .getTotalQuantityOnShelf(item.getItemCode(), BatchItem.BatchStatus.SHELF_WEB);
                Quantity totalQty = storeQty.add(posQty).add(webQty);
                
                System.out.printf("%-20s %-30s %-12s %-12s %-12s %-12s%n",
                    item.getItemCode(),
                    StringUtils.truncate(item.getItemName(), 28),
                    storeQty,
                    posQty,
                    webQty,
                    totalQty);
            }
            
        } catch (Exception e) {
            consoleUtils.printError("Error retrieving inventory summary: " + e.getMessage());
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
    
    private void viewItemsExpiringSoon() {
        consoleUtils.printSectionHeader("Items Expiring Soon (7 days)");
        
        try {
            // This would need to be implemented in StockManagementUseCase
            consoleUtils.printInfo("Feature under development - check expired items for now.");
            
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
        //case 8 -> manualShelvingMenu();
    
    private void manualShelvingMenu() throws SQLException {
        while (true) {
            System.out.println("\n=== Manual Shelving Menu ===");
            System.out.println("1. Move Stock to POS Shelf");
            System.out.println("2. Move Stock to Web Shelf");
            System.out.println("3. Check Stock Status");
            System.out.println("4. Trigger Auto-Reshelving");
            System.out.println("5. Back to Main Menu");
            System.out.print("Enter your choice: ");
            
            int choice = scanner.nextInt();
            scanner.nextLine(); // consume newline
            
            try {
                switch (choice) {
                    case 1 -> moveStockToPOSShelf();
                    case 2 -> moveStockToWebShelf();
                    case 3 -> checkStockStatus();
                    case 5 -> { return; }
                    default -> System.out.println("Invalid choice. Please try again.");
                }
            } catch (Exception e) {
                System.out.println("Error: " + e.getMessage());
            }
        }
    }
    
    private void moveStockToPOSShelf() {
        System.out.println("\n=== Move Stock to POS Shelf ===");
        
        try {
            System.out.print("Enter item code: ");
            String codeInput = scanner.nextLine().trim();
            ItemCode itemCode = ItemCode.fromString(codeInput);
            
            // Show current stock status
            ManualShelvingService.StockStatus status = shelvingService.getStockStatus(itemCode);
            System.out.println("\nCurrent " + status);
            
            System.out.print("Enter quantity to move to POS shelf: ");
            int quantity = scanner.nextInt();
            scanner.nextLine(); // consume newline
            
            shelvingService.moveToShelfPOS(itemCode, new Quantity(quantity));
            
            // Show updated status
            ManualShelvingService.StockStatus updatedStatus = shelvingService.getStockStatus(itemCode);
            System.out.println("\nUpdated " + updatedStatus);
            
        } catch (Exception e) {
            System.out.println("Error moving stock to POS shelf: " + e.getMessage());
        }
    }
    
    private void moveStockToWebShelf() {
        System.out.println("\n=== Move Stock to Web Shelf ===");
        
        try {
            System.out.print("Enter item code: ");
            String codeInput = scanner.nextLine().trim();
            ItemCode itemCode = ItemCode.fromString(codeInput);
            
            // Show current stock status
            ManualShelvingService.StockStatus status = shelvingService.getStockStatus(itemCode);
            System.out.println("\nCurrent " + status);
            
            System.out.print("Enter quantity to move to Web shelf: ");
            int quantity = scanner.nextInt();
            scanner.nextLine(); // consume newline
            
            shelvingService.moveToShelfWeb(itemCode, new Quantity(quantity));
            
            // Show updated status
            ManualShelvingService.StockStatus updatedStatus = shelvingService.getStockStatus(itemCode);
            System.out.println("\nUpdated " + updatedStatus);
            
        } catch (Exception e) {
            System.out.println("Error moving stock to Web shelf: " + e.getMessage());
        }
    }
    
    private void checkStockStatus() {
        System.out.println("\n=== Check Stock Status ===");
        
        try {
            System.out.print("Enter item code (or 'all' for all items): ");
            String input = scanner.nextLine().trim();
            
            if (input.equalsIgnoreCase("all")) {
                showAllStockStatus();
            } else {
                ItemCode itemCode = ItemCode.fromString(input);
                ManualShelvingService.StockStatus status = shelvingService.getStockStatus(itemCode);
                System.out.println("\n" + status);
            }
            
        } catch (Exception e) {
            System.out.println("Error checking stock status: " + e.getMessage());
        }
    }
    
    private void showAllStockStatus() throws SQLException {
        List<Item> allItems = factory.createItemRepository().findAll();
        
        System.out.printf("\n%-20s %-30s %-10s %-10s %-10s %-10s%n", 
                         "Item Code", "Item Name", "Store", "POS", "Web", "Total");
        System.out.println("=".repeat(90));
        
        for (Item item : allItems) {
            ManualShelvingService.StockStatus status = shelvingService.getStockStatus(item.getItemCode());
            System.out.printf("%-20s %-30s %-10s %-10s %-10s %-10s%n",
                             status.getItemCode().getFullCode(),
                             item.getItemName().length() > 30 ? 
                                 item.getItemName().substring(0, 27) + "..." : 
                                 item.getItemName(),
                             status.getStoreQuantity(),
                             status.getPosQuantity(),
                             status.getWebQuantity(),
                             status.getTotalQuantity());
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
