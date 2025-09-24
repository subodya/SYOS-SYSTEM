package com.syos.builders;

import com.syos.domain.entities.*;
import com.syos.domain.valueobjects.*;
import java.util.List;
import java.util.ArrayList;

/**
 * Builder Pattern implementation for creating complex Bill objects
 * Ensures all required fields are set and provides a fluent API
 */
public class BillBuilder {
    private int billId = 0;
    private Bill.TransactionType transactionType;
    private List<BillItem> items = new ArrayList<>();
    private Money discountAmount = Money.zero();
    private Money cashTendered = Money.zero();
    private Integer customerId;
    
    // Private constructor to enforce factory method usage
    private BillBuilder() {}
    
    /**
     * Factory method to create a new BillBuilder
     */
    public static BillBuilder newBill() {
        return new BillBuilder();
    }
    
    /**
     * Factory method for POS transactions
     */
    public static BillBuilder forPOSTransaction() {
        return new BillBuilder().withTransactionType(Bill.TransactionType.POS);
    }
    
    /**
     * Factory method for Web transactions
     */
    public static BillBuilder forWebTransaction() {
        return new BillBuilder().withTransactionType(Bill.TransactionType.WEB);
    }
    
    public BillBuilder withBillId(int billId) {
        if (billId < 0) {
            throw new IllegalArgumentException("Bill ID cannot be negative");
        }
        this.billId = billId;
        return this;
    }
    
    public BillBuilder withTransactionType(Bill.TransactionType transactionType) {
        if (transactionType == null) {
            throw new IllegalArgumentException("Transaction type cannot be null");
        }
        this.transactionType = transactionType;
        return this;
    }
    
    public BillBuilder addItem(BillItem item) {
        if (item == null) {
            throw new IllegalArgumentException("Bill item cannot be null");
        }
        
        // Check for duplicate items and merge if found
        boolean found = false;
        for (int i = 0; i < items.size(); i++) {
            BillItem existing = items.get(i);
            if (existing.getItemCode().equals(item.getItemCode())) {
                // Create merged item
                Quantity newQuantity = existing.getQuantity().add(item.getQuantity());
                BillItem merged = new BillItem(
                    existing.getItemCode(),
                    existing.getItemName(),
                    newQuantity,
                    existing.getUnitPrice()
                );
                items.set(i, merged);
                found = true;
                break;
            }
        }
        
        if (!found) {
            this.items.add(item);
        }
        
        return this;
    }
    
    public BillBuilder addItems(List<BillItem> items) {
        if (items == null) {
            throw new IllegalArgumentException("Items list cannot be null");
        }
        
        for (BillItem item : items) {
            addItem(item);
        }
        return this;
    }
    
    public BillBuilder addItem(ItemCode itemCode, String itemName, Quantity quantity, Money unitPrice) {
        if (itemCode == null || itemName == null || quantity == null || unitPrice == null) {
            throw new IllegalArgumentException("All item parameters must be non-null");
        }
        
        BillItem item = new BillItem(itemCode, itemName, quantity, unitPrice);
        return addItem(item);
    }
    
    public BillBuilder withDiscount(Money discountAmount) {
        if (discountAmount == null) {
            throw new IllegalArgumentException("Discount amount cannot be null");
        }
        
        if (discountAmount.isLessThan(Money.zero())) {
            throw new IllegalArgumentException("Discount amount cannot be negative");
        }
        
        this.discountAmount = discountAmount;
        return this;
    }
    
    public BillBuilder withCashTendered(Money cashTendered) {
        if (cashTendered == null) {
            throw new IllegalArgumentException("Cash tendered cannot be null");
        }
        
        if (cashTendered.isLessThan(Money.zero())) {
            throw new IllegalArgumentException("Cash tendered cannot be negative");
        }
        
        this.cashTendered = cashTendered;
        return this;
    }
    
    public BillBuilder forCustomer(Integer customerId) {
        if (customerId != null && customerId <= 0) {
            throw new IllegalArgumentException("Customer ID must be positive");
        }
        this.customerId = customerId;
        return this;
    }
    
    public BillBuilder clearItems() {
        this.items.clear();
        return this;
    }
    
    public BillBuilder removeItem(ItemCode itemCode) {
        items.removeIf(item -> item.getItemCode().equals(itemCode));
        return this;
    }
    
    /**
     * Build the Bill with validation
     */
    public Bill build() {
        validateBuildState();
        return new Bill(billId, transactionType, new ArrayList<>(items), 
                       discountAmount, cashTendered, customerId);
    }
    
    /**
     * Build and validate that payment is sufficient
     */
    public Bill buildWithPaymentValidation() {
        Bill bill = build();
        
        if (cashTendered.isLessThan(bill.getTotalAmount())) {
            throw new IllegalArgumentException(
                String.format("Insufficient payment. Required: %s, Tendered: %s", 
                            bill.getTotalAmount(), cashTendered));
        }
        
        return bill;
    }
    
    private void validateBuildState() {
        if (transactionType == null) {
            throw new IllegalStateException("Transaction type must be specified");
        }
        
        if (items.isEmpty()) {
            throw new IllegalStateException("Bill must contain at least one item");
        }
        
        if (transactionType == Bill.TransactionType.WEB && customerId == null) {
            throw new IllegalStateException("Customer ID is required for web transactions");
        }
        
        // Validate discount doesn't exceed total
        Money subtotal = calculateSubtotal();
        if (discountAmount.isGreaterThan(subtotal)) {
            throw new IllegalStateException("Discount amount cannot exceed subtotal");
        }
    }
    
    private Money calculateSubtotal() {
        Money total = Money.zero();
        for (BillItem item : items) {
            total = total.add(item.getTotalPrice());
        }
        return total;
    }
    
    /**
     * Get current subtotal for validation purposes
     */
    public Money getCurrentSubtotal() {
        return calculateSubtotal();
    }
    
    /**
     * Get current item count
     */
    public int getItemCount() {
        return items.size();
    }
    
    /**
     * Check if builder has items
     */
    public boolean hasItems() {
        return !items.isEmpty();
    }
    
    /**
     * Reset builder to initial state
     */
    public BillBuilder reset() {
        this.billId = 0;
        this.transactionType = null;
        this.items.clear();
        this.discountAmount = Money.zero();
        this.cashTendered = Money.zero();
        this.customerId = null;
        return this;
    }
}