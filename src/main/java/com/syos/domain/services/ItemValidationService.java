package com.syos.domain.services;

import com.syos.domain.valueobjects.ItemCode;
import com.syos.domain.exceptions.InvalidItemCodeException;

public class ItemValidationService {
    
    public void validateItemCode(ItemCode itemCode) {
        if (itemCode == null) {
            throw new InvalidItemCodeException("Item code cannot be null");
        }
        
        validateCategory(itemCode.getCategory());
        validateSubCategory(itemCode.getSubCategory());
        validateItemId(itemCode.getItemId());
        validateAttributes(itemCode.getAttributes());
    }
    
    private void validateCategory(String category) {
        if (category == null || category.trim().isEmpty()) {
            throw new InvalidItemCodeException("Category cannot be empty");
        }
        
        if (category.length() != 3) {
            throw new InvalidItemCodeException("Category must be exactly 3 characters");
        }
        
        if (!category.matches("^[A-Z]{3}$")) {
            throw new InvalidItemCodeException("Category must contain only uppercase letters");
        }
    }
    
    private void validateSubCategory(String subCategory) {
        if (subCategory == null || subCategory.trim().isEmpty()) {
            throw new InvalidItemCodeException("Sub-category cannot be empty");
        }
        
        if (subCategory.length() != 3) {
            throw new InvalidItemCodeException("Sub-category must be exactly 3 characters");
        }
        
        if (!subCategory.matches("^[A-Z]{3}$")) {
            throw new InvalidItemCodeException("Sub-category must contain only uppercase letters");
        }
    }
    
    private void validateItemId(String itemId) {
        if (itemId == null || itemId.trim().isEmpty()) {
            throw new InvalidItemCodeException("Item ID cannot be empty");
        }
        
        if (itemId.length() != 4) {
            throw new InvalidItemCodeException("Item ID must be exactly 4 characters");
        }
        
        if (!itemId.matches("^[0-9]{4}$")) {
            throw new InvalidItemCodeException("Item ID must contain only numbers");
        }
    }
    
    private void validateAttributes(String attributes) {
        if (attributes != null && attributes.length() > 10) {
            throw new InvalidItemCodeException("Attributes cannot exceed 10 characters");
        }
        
        if (attributes != null && !attributes.matches("^[A-Z0-9]*$")) {
            throw new InvalidItemCodeException("Attributes must contain only uppercase letters and numbers");
        }
    }
    
    public boolean isValidItemCodeFormat(String codeString) {
        try {
            ItemCode itemCode = ItemCode.fromString(codeString);
            validateItemCode(itemCode);
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
