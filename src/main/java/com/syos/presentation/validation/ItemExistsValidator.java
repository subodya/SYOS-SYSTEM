package com.syos.presentation.validation;

import com.syos.domain.entities.Item;
import com.syos.domain.interfaces.IItemRepository;
import com.syos.domain.valueobjects.ItemCode;
import com.syos.domain.valueobjects.Quantity;
import java.util.Optional;

public class ItemExistsValidator extends ItemValidationHandler {
    private final IItemRepository itemRepository;
    
    public ItemExistsValidator(IItemRepository itemRepository) {
        this.itemRepository = itemRepository;
    }
    
    @Override
    public boolean validate(ItemCode itemCode, Quantity quantity) {
        Optional<Item> item = itemRepository.findByCode(itemCode);
        if (item.isEmpty()) {
            System.out.println("Error: Item " + itemCode + " does not exist");
            return false;
        }
        return callNext(itemCode, quantity);
    }
}