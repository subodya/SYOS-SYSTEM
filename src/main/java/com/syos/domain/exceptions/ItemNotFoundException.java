package com.syos.domain.exceptions;

public class ItemNotFoundException extends RuntimeException {
    private final String itemCode;
    
    public ItemNotFoundException(String itemCode) {
        super("Item not found with code: " + itemCode);
        this.itemCode = itemCode;
    }
    
    public String getItemCode() {
        return itemCode;
    }
}