package com.syos.application.usecases;

import com.syos.domain.entities.*;
import com.syos.domain.interfaces.*;
import com.syos.domain.valueobjects.*;
import java.util.List;
import java.util.Optional;

public class ItemManagementUseCase {
    private final IItemRepository itemRepository;
    private final ICategoryRepository categoryRepository;
    
    public ItemManagementUseCase(IItemRepository itemRepository, 
                                ICategoryRepository categoryRepository) {
        this.itemRepository = itemRepository;
        this.categoryRepository = categoryRepository;
    }
    
    public void addNewItem(ItemCode itemCode, String itemName, Money basePrice, 
                          Quantity reorderLevel, String unitType, String categoryCode) {
        // Validate category exists
        if (categoryRepository.findByCode(categoryCode).isEmpty()) {
            throw new IllegalArgumentException("Category does not exist: " + categoryCode);
        }
        
        // Check if item already exists
        if (itemRepository.findByCode(itemCode).isPresent()) {
            throw new IllegalArgumentException("Item already exists: " + itemCode);
        }
        
        // Create and save item
        Item item = new Item(itemCode, itemName, basePrice, reorderLevel, unitType, categoryCode);
        itemRepository.save(item);
    }
    
    public Optional<Item> findItemByCode(ItemCode itemCode) {
        return itemRepository.findByCode(itemCode);
    }
    
    public List<Item> getAllItems() {
        return itemRepository.findAll();
    }
    
    public List<Item> getItemsByCategory(String categoryCode) {
        return itemRepository.findByCategory(categoryCode);
    }
}