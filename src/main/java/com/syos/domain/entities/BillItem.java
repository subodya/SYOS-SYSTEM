package com.syos.domain.entities;

import com.syos.domain.valueobjects.*;

public class BillItem {
    private final ItemCode itemCode;
    private final String itemName;
    private final Quantity quantity;
    private final Money unitPrice;
    private final Money totalPrice;
    
    public BillItem(ItemCode itemCode, String itemName, Quantity quantity, Money unitPrice) {
        this.itemCode = itemCode;
        this.itemName = itemName;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
        this.totalPrice = unitPrice.multiply(quantity.getValue());
    }
    
    // Getters
    public ItemCode getItemCode() { return itemCode; }
    public String getItemName() { return itemName; }
    public Quantity getQuantity() { return quantity; }
    public Money getUnitPrice() { return unitPrice; }
    public Money getTotalPrice() { return totalPrice; }
}