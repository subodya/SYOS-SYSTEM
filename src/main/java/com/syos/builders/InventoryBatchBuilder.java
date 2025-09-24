package com.syos.builders;

import com.syos.domain.entities.BatchItem;
import com.syos.domain.valueobjects.*;
import java.time.LocalDate;

/**
 * Builder Pattern for creating InventoryBatch objects
 * Provides validation and business rule enforcement
 */
public class InventoryBatchBuilder {
    private ItemCode itemCode;
    private LocalDate purchaseDate = LocalDate.now(); // Default to today
    private LocalDate expiryDate;
    private Quantity quantity;
    private Money costPrice;
    private BatchItem.BatchStatus status = BatchItem.BatchStatus.STORE; // Default status
    
    private InventoryBatchBuilder() {}
    
    public static InventoryBatchBuilder newBatch() {
        return new InventoryBatchBuilder();
    }
    
    public static InventoryBatchBuilder forItem(ItemCode itemCode) {
        return new InventoryBatchBuilder().withItemCode(itemCode);
    }
    
    public static InventoryBatchBuilder forItem(String itemCodeString) {
        ItemCode code = ItemCode.fromString(itemCodeString);
        return new InventoryBatchBuilder().withItemCode(code);
    }
    
    public InventoryBatchBuilder withItemCode(ItemCode itemCode) {
        if (itemCode == null) {
            throw new IllegalArgumentException("Item code cannot be null");
        }
        this.itemCode = itemCode;
        return this;
    }
    
    public InventoryBatchBuilder purchasedOn(LocalDate purchaseDate) {
        if (purchaseDate == null) {
            throw new IllegalArgumentException("Purchase date cannot be null");
        }
        
        if (purchaseDate.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("Purchase date cannot be in the future");
        }
        
        this.purchaseDate = purchaseDate;
        return this;
    }
    
    public InventoryBatchBuilder purchasedToday() {
        return purchasedOn(LocalDate.now());
    }
    
    public InventoryBatchBuilder withExpiryDate(LocalDate expiryDate) {
        if (expiryDate != null && expiryDate.isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Expiry date cannot be in the past");
        }
        
        this.expiryDate = expiryDate;
        return this;
    }
    
    public InventoryBatchBuilder expiringIn(int days) {
        if (days <= 0) {
            throw new IllegalArgumentException("Expiry days must be positive");
        }
        return withExpiryDate(LocalDate.now().plusDays(days));
    }
    
    public InventoryBatchBuilder nonPerishable() {
        this.expiryDate = null;
        return this;
    }
    
    public InventoryBatchBuilder withQuantity(Quantity quantity) {
        if (quantity == null) {
            throw new IllegalArgumentException("Quantity cannot be null");
        }
        
        if (quantity.isZero()) {
            throw new IllegalArgumentException("Quantity must be greater than zero");
        }
        
        if (quantity.getValue() > 100000) {
            throw new IllegalArgumentException("Quantity cannot exceed 100,000");
        }
        
        this.quantity = quantity;
        return this;
    }
    
    public InventoryBatchBuilder withQuantity(int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be positive");
        }
        return withQuantity(new Quantity(quantity));
    }
    
    public InventoryBatchBuilder withCostPrice(Money costPrice) {
        if (costPrice == null) {
            throw new IllegalArgumentException("Cost price cannot be null");
        }
        
        if (costPrice.isLessThan(Money.zero())) {
            throw new IllegalArgumentException("Cost price cannot be negative");
        }
        
        this.costPrice = costPrice;
        return this;
    }
    
    public InventoryBatchBuilder withCostPrice(double price) {
        if (price < 0) {
            throw new IllegalArgumentException("Cost price cannot be negative");
        }
        return withCostPrice(new Money(price));
    }
    
    public InventoryBatchBuilder withStatus(BatchItem.BatchStatus status) {
        if (status == null) {
            throw new IllegalArgumentException("Status cannot be null");
        }
        this.status = status;
        return this;
    }
    
    public InventoryBatchBuilder inStore() {
        return withStatus(BatchItem.BatchStatus.STORE);
    }
    
    public InventoryBatchBuilder onPOSShelf() {
        return withStatus(BatchItem.BatchStatus.SHELF_POS);
    }
    
    public InventoryBatchBuilder onWebShelf() {
        return withStatus(BatchItem.BatchStatus.SHELF_WEB);
    }
    
    /**
     * Create batch for perishable items with validation
     */
    public InventoryBatchBuilder asPerishableItem(int shelfLifeDays) {
        if (shelfLifeDays <= 0) {
            throw new IllegalArgumentException("Shelf life must be positive");
        }
        
        if (shelfLifeDays > 3650) { // More than 10 years seems unlikely
            throw new IllegalArgumentException("Shelf life seems unrealistic: " + shelfLifeDays + " days");
        }
        
        return withExpiryDate(purchaseDate.plusDays(shelfLifeDays));
    }
    
    public BatchItem build() {
        validateBuildState();
        
        BatchItem batch = new BatchItem(
            0, // Auto-generated ID
            itemCode,
            purchaseDate,
            expiryDate,
            quantity,
            costPrice
        );
        
        if (status != BatchItem.BatchStatus.STORE) {
            batch.updateStatus(status);
        }
        
        return batch;
    }
    
    /**
     * Build with additional business rule validation
     */
    public BatchItem buildWithValidation() {
        BatchItem batch = build();
        
        // Additional business validations
        if (batch.isExpired()) {
            throw new IllegalStateException("Cannot create batch that is already expired");
        }
        
        if (batch.isExpiringSoon(3)) {
            System.out.println("Warning: Batch expires within 3 days - " + batch.getExpiryDate());
        }
        
        return batch;
    }
    
    private void validateBuildState() {
        if (itemCode == null) {
            throw new IllegalStateException("Item code must be specified");
        }
        
        if (purchaseDate == null) {
            throw new IllegalStateException("Purchase date must be specified");
        }
        
        if (quantity == null) {
            throw new IllegalStateException("Quantity must be specified");
        }
        
        if (costPrice == null) {
            throw new IllegalStateException("Cost price must be specified");
        }
        
        // Business rule validations
        if (expiryDate != null && expiryDate.isBefore(purchaseDate)) {
            throw new IllegalStateException("Expiry date cannot be before purchase date");
        }
        
        if (expiryDate != null && expiryDate.equals(purchaseDate)) {
            throw new IllegalStateException("Expiry date cannot be the same as purchase date");
        }
    }
    
    /**
     * Reset builder to initial state
     */
    public InventoryBatchBuilder reset() {
        this.itemCode = null;
        this.purchaseDate = LocalDate.now();
        this.expiryDate = null;
        this.quantity = null;
        this.costPrice = null;
        this.status = BatchItem.BatchStatus.STORE;
        return this;
    }
    
    /**
     * Get days until expiry (for validation/information)
     */
    public int getDaysUntilExpiry() {
        if (expiryDate == null) {
            return Integer.MAX_VALUE; // Non-perishable
        }
        return (int) java.time.temporal.ChronoUnit.DAYS.between(LocalDate.now(), expiryDate);
    }
}