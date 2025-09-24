package com.syos.application.dto;

import com.syos.domain.valueobjects.ItemCode;
import com.syos.domain.valueobjects.Quantity;

public class BillItemRequest {
    private final ItemCode itemCode;
    private final Quantity quantity;
    
    public BillItemRequest(ItemCode itemCode, Quantity quantity) {
        this.itemCode = itemCode;
        this.quantity = quantity;
    }
    
    public ItemCode getItemCode() { return itemCode; }
    public Quantity getQuantity() { return quantity; }
}