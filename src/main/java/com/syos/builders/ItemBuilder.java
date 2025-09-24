package com.syos.builders;

import com.syos.domain.entities.Item;
import com.syos.domain.valueobjects.*;

/**
 * Builder Pattern implementation for creating Item objects
 * Provides validation and default values
 */
public class ItemBuilder {
    private ItemCode itemCode;
    private String itemName;
    private Money basePrice;
    private Quantity reorderLevel = new Quantity(50); // Default reorder level
    private String unitType = "PIECE"; // Default unit type
    private String category;
    
    private ItemBuilder() {}
    
    public static ItemBuilder newItem() {
        return new ItemBuilder();
    }
    
    public static ItemBuilder newItem(String category, String subCategory, String itemId) {
        return new ItemBuilder().withItemCode(category, subCategory, itemId, null);
    }
    
    public ItemBuilder withItemCode(ItemCode itemCode) {
        if (itemCode == null) {
            throw new IllegalArgumentException("Item code cannot be null");
        }
        this.itemCode = itemCode;
        this.category = itemCode.getCategory(); // Auto-set category from item code
        return this;
    }
    
    public ItemBuilder withItemCode(String category, String subCategory, String itemId, String attributes) {
        this.itemCode = new ItemCode(category, subCategory, itemId, attributes);
        this.category = category.toUpperCase();
        return this;
    }
    
    public ItemBuilder withName(String itemName) {
        if (itemName == null || itemName.trim().isEmpty()) {
            throw new IllegalArgumentException("Item name cannot be null or empty");
        }
        
        if (itemName.length() > 100) {
            throw new IllegalArgumentException("Item name cannot exceed 100 characters");
        }
        
        this.itemName = itemName.trim();
        return this;
    }
    
    public ItemBuilder withPrice(Money basePrice) {
        if (basePrice == null) {
            throw new IllegalArgumentException("Base price cannot be null");
        }
        
        if (basePrice.isLessThan(Money.zero())) {
            throw new IllegalArgumentException("Base price cannot be negative");
        }
        
        this.basePrice = basePrice;
        return this;
    }
    
    public ItemBuilder withPrice(double price) {
        if (price < 0) {
            throw new IllegalArgumentException("Price cannot be negative");
        }
        return withPrice(new Money(price));
    }
    
    public ItemBuilder withReorderLevel(Quantity reorderLevel) {
        if (reorderLevel == null) {
            throw new IllegalArgumentException("Reorder level cannot be null");
        }
        
        if (reorderLevel.getValue() > 10000) {
            throw new IllegalArgumentException("Reorder level cannot exceed 10,000");
        }
        
        this.reorderLevel = reorderLevel;
        return this;
    }
    
    public ItemBuilder withReorderLevel(int level) {
        if (level < 0) {
            throw new IllegalArgumentException("Reorder level cannot be negative");
        }
        return withReorderLevel(new Quantity(level));
    }
    
    public ItemBuilder withUnitType(String unitType) {
        if (unitType == null || unitType.trim().isEmpty()) {
            throw new IllegalArgumentException("Unit type cannot be null or empty");
        }
        
        this.unitType = unitType.trim().toUpperCase();
        
        // Validate unit type
        if (!isValidUnitType(this.unitType)) {
            throw new IllegalArgumentException("Invalid unit type: " + unitType);
        }
        
        return this;
    }
    
    public ItemBuilder withCategory(String category) {
        if (category == null || category.trim().isEmpty()) {
            throw new IllegalArgumentException("Category cannot be null or empty");
        }
        
        this.category = category.trim().toUpperCase();
        return this;
    }
    
    /**
     * Set as food item with appropriate defaults
     */
    public ItemBuilder asFoodItem() {
        return withCategory("FOD").withUnitType("KG");
    }
    
    /**
     * Set as stationery item with appropriate defaults
     */
    public ItemBuilder asStationeryItem() {
        return withCategory("STA").withUnitType("PIECE");
    }
    
    /**
     * Set as cleaning item with appropriate defaults
     */
    public ItemBuilder asCleaningItem() {
        return withCategory("CLN").withUnitType("BOTTLE");
    }
    
    public Item build() {
        validateBuildState();
        return new Item(itemCode, itemName, basePrice, reorderLevel, unitType, category);
    }
    
    private void validateBuildState() {
        if (itemCode == null) {
            throw new IllegalStateException("Item code must be specified");
        }
        
        if (itemName == null || itemName.trim().isEmpty()) {
            throw new IllegalStateException("Item name must be specified");
        }
        
        if (basePrice == null) {
            throw new IllegalStateException("Base price must be specified");
        }
        
        if (category == null || category.trim().isEmpty()) {
            throw new IllegalStateException("Category must be specified");
        }
        
        // Ensure category matches item code
        if (!itemCode.getCategory().equals(category)) {
            throw new IllegalStateException("Category must match item code category");
        }
    }
    
    private boolean isValidUnitType(String unitType) {
        String[] validUnitTypes = {
            "PIECE", "KG", "GRAM", "LITER", "ML", "BOTTLE", "BAG", "BOX", 
            "PACKET", "SHEET", "ROLL", "METER", "CM", "PAIR", "SET"
        };
        
        for (String validType : validUnitTypes) {
            if (validType.equals(unitType)) {
                return true;
            }
        }
        return false;
    }
    
    /**
     * Reset builder to initial state
     */
    public ItemBuilder reset() {
        this.itemCode = null;
        this.itemName = null;
        this.basePrice = null;
        this.reorderLevel = new Quantity(50);
        this.unitType = "PIECE";
        this.category = null;
        return this;
    }
}