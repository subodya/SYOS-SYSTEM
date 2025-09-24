package com.syos.presentation.validation;

import com.syos.domain.valueobjects.ItemCode;
import com.syos.domain.valueobjects.Quantity;

public class ValidationChain {
    private final ItemValidationHandler firstHandler;
    
    public ValidationChain(ItemValidationHandler firstHandler) {
        this.firstHandler = firstHandler;
    }
    
    public boolean validate(ItemCode itemCode, Quantity quantity) {
        if (firstHandler != null) {
            return firstHandler.validate(itemCode, quantity);
        }
        return true;
    }
}