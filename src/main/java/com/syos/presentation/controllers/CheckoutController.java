package com.syos.presentation.controllers;

import com.syos.application.usecases.CheckoutUseCase;
import com.syos.application.usecases.ItemManagementUseCase;
import com.syos.application.factories.ComponentFactory;
import com.syos.application.dto.BillItemRequest;
import com.syos.domain.entities.*;
import com.syos.domain.valueobjects.*;
import com.syos.infrastructure.utils.StringUtils;
import com.syos.infrastructure.utils.ValidationUtils;
import com.syos.presentation.validation.ItemExistsValidator;
import com.syos.presentation.validation.StockAvailabilityValidator;
import com.syos.presentation.validation.ValidationChain;
import java.util.List;
import java.util.ArrayList;
import java.util.logging.Logger;
import java.util.logging.Level;
import java.sql.SQLException;

/**
 * Controller for handling checkout operations
 * Coordinates between presentation layer and application services
 */
public class CheckoutController {
    private static final Logger LOGGER = Logger.getLogger(CheckoutController.class.getName());
    
    private final CheckoutUseCase checkoutUseCase;
    private final ItemManagementUseCase itemManagementUseCase;
    private final ComponentFactory componentFactory;
    
    public CheckoutController() throws SQLException {
        this.componentFactory = ComponentFactory.getInstance();
        this.checkoutUseCase = componentFactory.createCheckoutUseCase();
        this.itemManagementUseCase = componentFactory.createItemManagementUseCase();
        
        LOGGER.info("CheckoutController initialized successfully");
    }
    
    /**
     * Process a complete checkout transaction
     */
    public CheckoutResult processCheckout(CheckoutRequest request) {
        try {
            LOGGER.info("Processing checkout for transaction type: " + 
                       (request.isWebTransaction() ? "WEB" : "POS"));
            
            // Validate request
            validateCheckoutRequest(request);
            
            // Validate individual items
            ValidationChain validationChain = createValidationChain(request.isWebTransaction());
            for (BillItemRequest item : request.getItems()) {
                if (!validationChain.validate(item.getItemCode(), item.getQuantity())) {
                    return CheckoutResult.failure("Validation failed for item: " + item.getItemCode());
                }
            }
            
            // Calculate totals for validation
            Money subtotal = calculateSubtotal(request.getItems());
            Money finalTotal = subtotal.subtract(request.getDiscountAmount());
            
            // Validate payment
            if (request.getCashTendered().isLessThan(finalTotal)) {
                return CheckoutResult.failure(
                    String.format("Insufficient payment. Required: %s, Tendered: %s", 
                                finalTotal, request.getCashTendered()));
            }
            
            // Process the checkout
            Bill bill = checkoutUseCase.processCheckout(
                request.getItems(),
                request.getDiscountAmount(),
                request.getCashTendered(),
                request.getCustomerId(),
                request.isWebTransaction()
            );
            
            LOGGER.info("Checkout processed successfully. Bill ID: " + bill.getBillId());
            return CheckoutResult.success(bill);
            
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Checkout processing failed", e);
            return CheckoutResult.failure("Checkout failed: " + e.getMessage());
        }
    }
    
    /**
     * Calculate subtotal for list of items
     */
    public Money calculateSubtotal(List<BillItemRequest> items) throws SQLException {
        Money subtotal = Money.zero();
        
        for (BillItemRequest request : items) {
            var itemOpt = itemManagementUseCase.findItemByCode(request.getItemCode());
            if (itemOpt.isPresent()) {
                Item item = itemOpt.get();
                Money itemTotal = item.getBasePrice().multiply(request.getQuantity().getValue());
                subtotal = subtotal.add(itemTotal);
            } else {
                throw new IllegalArgumentException("Item not found: " + request.getItemCode());
            }
        }
        
        return subtotal;
    }
    
    /**
     * Validate item availability for transaction type
     */
    public ItemAvailabilityResult checkItemAvailability(ItemCode itemCode, Quantity quantity, boolean isWebTransaction) {
        try {
            // Check if item exists
            var itemOpt = itemManagementUseCase.findItemByCode(itemCode);
            if (itemOpt.isEmpty()) {
                return ItemAvailabilityResult.notFound("Item not found: " + itemCode);
            }
            
            // Check stock availability
            BatchItem.BatchStatus shelfType = isWebTransaction ? 
                BatchItem.BatchStatus.SHELF_WEB : BatchItem.BatchStatus.SHELF_POS;
            
            Quantity available = componentFactory.createInventoryRepository()
                .getTotalQuantityOnShelf(itemCode, shelfType);
            
            if (available.isLessThan(quantity)) {
                return ItemAvailabilityResult.insufficientStock(
                    itemCode, available, quantity);
            }
            
            return ItemAvailabilityResult.available(itemOpt.get(), available);
            
        } catch (Exception e) {
            LOGGER.log(Level.WARNING, "Error checking item availability: " + itemCode, e);
            return ItemAvailabilityResult.error("Error checking availability: " + e.getMessage());
        }
    }
    
    /**
     * Get item details for display
     */
    public ItemDetailsResult getItemDetails(String itemCodeString) {
        try {
            ItemCode itemCode = ItemCode.fromString(itemCodeString);
            var itemOpt = itemManagementUseCase.findItemByCode(itemCode);
            
            if (itemOpt.isEmpty()) {
                return ItemDetailsResult.notFound();
            }
            
            Item item = itemOpt.get();
            
            // Get stock levels
            Quantity storeQty = componentFactory.createInventoryRepository()
                .getTotalQuantityInStore(itemCode);
            Quantity posQty = componentFactory.createInventoryRepository()
                .getTotalQuantityOnShelf(itemCode, BatchItem.BatchStatus.SHELF_POS);
            Quantity webQty = componentFactory.createInventoryRepository()
                .getTotalQuantityOnShelf(itemCode, BatchItem.BatchStatus.SHELF_WEB);
            
            return ItemDetailsResult.found(item, storeQty, posQty, webQty);
            
        } catch (Exception e) {
            LOGGER.log(Level.WARNING, "Error getting item details: " + itemCodeString, e);
            return ItemDetailsResult.error("Error retrieving item details: " + e.getMessage());
        }
    }
    
    private void validateCheckoutRequest(CheckoutRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Checkout request cannot be null");
        }
        
        if (request.getItems() == null || request.getItems().isEmpty()) {
            throw new IllegalArgumentException("Checkout must contain at least one item");
        }
        
        if (request.getItems().size() > 100) {
            throw new IllegalArgumentException("Too many items in single transaction (max 100)");
        }
        
        if (request.getCashTendered() == null) {
            throw new IllegalArgumentException("Cash tendered must be specified");
        }
        
        if (request.getCashTendered().isLessThan(Money.zero())) {
            throw new IllegalArgumentException("Cash tendered cannot be negative");
        }
        
        if (request.getDiscountAmount() != null && request.getDiscountAmount().isLessThan(Money.zero())) {
            throw new IllegalArgumentException("Discount amount cannot be negative");
        }
        
        // Web transaction specific validation
        if (request.isWebTransaction() && request.getCustomerId() == null) {
            throw new IllegalArgumentException("Customer ID is required for web transactions");
        }
    }
    
    private ValidationChain createValidationChain(boolean isWebTransaction) throws SQLException {
        try {
            // Create concrete validation handlers
            ItemExistsValidator itemExistsValidator = new ItemExistsValidator(
                componentFactory.createItemRepository()
            );
            
            StockAvailabilityValidator stockValidator = new StockAvailabilityValidator(
                componentFactory.createInventoryRepository(), 
                isWebTransaction
            );
            
            // Chain the validators: ItemExists -> StockAvailability
            itemExistsValidator.setNext(stockValidator);
            
            // Create validation chain with the first handler
            return new ValidationChain(itemExistsValidator);
            
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Failed to create validation chain", e);
            throw e;
        }
    }
    
    // ============================================================================
    // RESULT CLASSES
    // ============================================================================
    
    public static class CheckoutRequest {
        private final List<BillItemRequest> items;
        private final Money discountAmount;
        private final Money cashTendered;
        private final Integer customerId;
        private final boolean isWebTransaction;
        
        public CheckoutRequest(List<BillItemRequest> items, Money discountAmount, 
                             Money cashTendered, Integer customerId, boolean isWebTransaction) {
            this.items = new ArrayList<>(items);
            this.discountAmount = discountAmount != null ? discountAmount : Money.zero();
            this.cashTendered = cashTendered;
            this.customerId = customerId;
            this.isWebTransaction = isWebTransaction;
        }
        
        // Getters
        public List<BillItemRequest> getItems() { return new ArrayList<>(items); }
        public Money getDiscountAmount() { return discountAmount; }
        public Money getCashTendered() { return cashTendered; }
        public Integer getCustomerId() { return customerId; }
        public boolean isWebTransaction() { return isWebTransaction; }
    }
    
    public static class CheckoutResult {
        private final boolean success;
        private final String message;
        private final Bill bill;
        
        private CheckoutResult(boolean success, String message, Bill bill) {
            this.success = success;
            this.message = message;
            this.bill = bill;
        }
        
        public static CheckoutResult success(Bill bill) {
            return new CheckoutResult(true, "Checkout completed successfully", bill);
        }
        
        public static CheckoutResult failure(String message) {
            return new CheckoutResult(false, message, null);
        }
        
        // Getters
        public boolean isSuccess() { return success; }
        public String getMessage() { return message; }
        public Bill getBill() { return bill; }
    }
    
    public static class ItemAvailabilityResult {
        private final boolean available;
        private final String message;
        private final Item item;
        private final Quantity availableQuantity;
        
        private ItemAvailabilityResult(boolean available, String message, Item item, Quantity availableQuantity) {
            this.available = available;
            this.message = message;
            this.item = item;
            this.availableQuantity = availableQuantity;
        }
        
        public static ItemAvailabilityResult available(Item item, Quantity availableQuantity) {
            return new ItemAvailabilityResult(true, "Item available", item, availableQuantity);
        }
        
        public static ItemAvailabilityResult notFound(String message) {
            return new ItemAvailabilityResult(false, message, null, null);
        }
        
        public static ItemAvailabilityResult insufficientStock(ItemCode itemCode, Quantity available, Quantity requested) {
            return new ItemAvailabilityResult(false, 
                String.format("Insufficient stock for %s. Available: %s, Requested: %s", 
                            itemCode, available, requested), null, available);
        }
        
        public static ItemAvailabilityResult error(String message) {
            return new ItemAvailabilityResult(false, message, null, null);
        }
        
        // Getters
        public boolean isAvailable() { return available; }
        public String getMessage() { return message; }
        public Item getItem() { return item; }
        public Quantity getAvailableQuantity() { return availableQuantity; }
    }
    
    public static class ItemDetailsResult {
        private final boolean found;
        private final String message;
        private final Item item;
        private final Quantity storeQuantity;
        private final Quantity posQuantity;
        private final Quantity webQuantity;
        
        private ItemDetailsResult(boolean found, String message, Item item, 
                                Quantity storeQuantity, Quantity posQuantity, Quantity webQuantity) {
            this.found = found;
            this.message = message;
            this.item = item;
            this.storeQuantity = storeQuantity;
            this.posQuantity = posQuantity;
            this.webQuantity = webQuantity;
        }
        
        public static ItemDetailsResult found(Item item, Quantity storeQty, Quantity posQty, Quantity webQty) {
            return new ItemDetailsResult(true, "Item found", item, storeQty, posQty, webQty);
        }
        
        public static ItemDetailsResult notFound() {
            return new ItemDetailsResult(false, "Item not found", null, null, null, null);
        }
        
        public static ItemDetailsResult error(String message) {
            return new ItemDetailsResult(false, message, null, null, null, null);
        }
        
        // Getters
        public boolean isFound() { return found; }
        public String getMessage() { return message; }
        public Item getItem() { return item; }
        public Quantity getStoreQuantity() { return storeQuantity; }
        public Quantity getPosQuantity() { return posQuantity; }
        public Quantity getWebQuantity() { return webQuantity; }
    }
}