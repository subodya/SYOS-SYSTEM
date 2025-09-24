package com.syos.presentation.validation;

import com.syos.domain.valueobjects.ItemCode;
import com.syos.domain.valueobjects.Quantity;

public abstract class ItemValidationHandler {
    protected ItemValidationHandler nextHandler;
    
    public void setNext(ItemValidationHandler handler) {
        this.nextHandler = handler;
    }
    
    public abstract boolean validate(ItemCode itemCode, Quantity quantity);
    
    protected boolean callNext(ItemCode itemCode, Quantity quantity) {
        if (nextHandler != null) {
            return nextHandler.validate(itemCode, quantity);
        }
        return true;
    }
}