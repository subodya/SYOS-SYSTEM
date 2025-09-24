package com.syos.application.dto;

import com.syos.domain.valueobjects.*;
import java.time.LocalDate;

public class InventoryBatchDto {
    private final ItemCode itemCode;
    private final LocalDate purchaseDate;
    private final LocalDate expiryDate;
    private final Quantity quantity;
    private final Money costPrice;
    
    public InventoryBatchDto(ItemCode itemCode, LocalDate purchaseDate, 
                            LocalDate expiryDate, Quantity quantity, Money costPrice) {
        this.itemCode = itemCode;
        this.purchaseDate = purchaseDate;
        this.expiryDate = expiryDate;
        this.quantity = quantity;
        this.costPrice = costPrice;
    }
    
    // Getters
    public ItemCode getItemCode() { return itemCode; }
    public LocalDate getPurchaseDate() { return purchaseDate; }
    public LocalDate getExpiryDate() { return expiryDate; }
    public Quantity getQuantity() { return quantity; }
    public Money getCostPrice() { return costPrice; }
}