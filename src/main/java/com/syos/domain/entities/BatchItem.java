package com.syos.domain.entities;

import com.syos.domain.valueobjects.*;
import java.time.LocalDate;

public class BatchItem {
    private final int batchId;
    private final ItemCode itemCode;
    private final LocalDate purchaseDate;
    private final LocalDate expiryDate;
    private Quantity quantity;
    private final Money costPrice;
    private BatchStatus status;
    
    public enum BatchStatus {
        STORE, SHELF_POS, SHELF_WEB, SOLD, EXPIRED
    }
    
    public BatchItem(int batchId, ItemCode itemCode, LocalDate purchaseDate, 
                    LocalDate expiryDate, Quantity quantity, Money costPrice) {
        this.batchId = batchId;
        this.itemCode = itemCode;
        this.purchaseDate = purchaseDate;
        this.expiryDate = expiryDate;
        this.quantity = quantity;
        this.costPrice = costPrice;
        this.status = BatchStatus.STORE;
    }
    
    public boolean isExpired() {
        return expiryDate != null && LocalDate.now().isAfter(expiryDate);
    }
    
    public boolean isExpiringSoon(int daysThreshold) {
        return expiryDate != null && LocalDate.now().plusDays(daysThreshold).isAfter(expiryDate);
    }
    
    public void reduceQuantity(Quantity reduction) {
        this.quantity = this.quantity.subtract(reduction);
    }
    
    public void updateStatus(BatchStatus newStatus) {
        this.status = newStatus;
    }
    
    // Getters
    public int getBatchId() { return batchId; }
    public ItemCode getItemCode() { return itemCode; }
    public LocalDate getPurchaseDate() { return purchaseDate; }
    public LocalDate getExpiryDate() { return expiryDate; }
    public Quantity getQuantity() { return quantity; }
    public Money getCostPrice() { return costPrice; }
    public BatchStatus getStatus() { return status; }
}