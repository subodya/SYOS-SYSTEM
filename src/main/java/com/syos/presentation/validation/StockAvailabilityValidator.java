package com.syos.presentation.validation;

import com.syos.domain.entities.BatchItem;
import com.syos.domain.interfaces.IInventoryRepository;
import com.syos.domain.valueobjects.ItemCode;
import com.syos.domain.valueobjects.Quantity;

public class StockAvailabilityValidator extends ItemValidationHandler {
    private final IInventoryRepository inventoryRepository;
    private final boolean isWebTransaction;
    
    public StockAvailabilityValidator(IInventoryRepository inventoryRepository, boolean isWebTransaction) {
        this.inventoryRepository = inventoryRepository;
        this.isWebTransaction = isWebTransaction;
    }
    
    @Override
    public boolean validate(ItemCode itemCode, Quantity quantity) {
        BatchItem.BatchStatus shelfType = isWebTransaction ? 
            BatchItem.BatchStatus.SHELF_WEB : BatchItem.BatchStatus.SHELF_POS;
        
        Quantity available = inventoryRepository.getTotalQuantityOnShelf(itemCode, shelfType);
        if (available.isLessThan(quantity)) {
            System.out.println("Error: Insufficient stock for " + itemCode + 
                             ". Available: " + available + ", Requested: " + quantity);
            return false;
        }
        return callNext(itemCode, quantity);
    }
}
