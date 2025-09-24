package com.syos.domain.entities;

import com.syos.domain.valueobjects.*;

public class Item {
    private final ItemCode itemCode;
    private final String itemName;
    private final Money basePrice;
    private final Quantity reorderLevel;
    private final String unitType;
    private final String category;
    
    public Item(ItemCode itemCode, String itemName, Money basePrice, 
               Quantity reorderLevel, String unitType, String category) {
        this.itemCode = itemCode;
        this.itemName = itemName;
        this.basePrice = basePrice;
        this.reorderLevel = reorderLevel;
        this.unitType = unitType;
        this.category = category;
    }
    
    // Getters
    public ItemCode getItemCode() { return itemCode; }
    public String getItemName() { return itemName; }
    public Money getBasePrice() { return basePrice; }
    public Quantity getReorderLevel() { return reorderLevel; }
    public String getUnitType() { return unitType; }
    public String getCategory() { return category; }
    
    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        Item item = (Item) obj;
        return itemCode.equals(item.itemCode);
    }
    
    @Override
    public int hashCode() {
        return itemCode.hashCode();
    }
}