package com.syos.domain.exceptions;

public class InsufficientStockException extends RuntimeException {
    private final String itemCode;
    private final int requested;
    private final int available;
    
    public InsufficientStockException(String itemCode, int requested, int available) {
        super(String.format("Insufficient stock for item %s. Requested: %d, Available: %d", 
                           itemCode, requested, available));
        this.itemCode = itemCode;
        this.requested = requested;
        this.available = available;
    }
    
    public String getItemCode() { return itemCode; }
    public int getRequested() { return requested; }
    public int getAvailable() { return available; }
}