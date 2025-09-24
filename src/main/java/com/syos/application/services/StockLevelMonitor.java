package com.syos.application.services;

import com.syos.domain.entities.*;
import com.syos.domain.interfaces.*;
import java.util.List;
import java.util.Observable;

@SuppressWarnings("deprecation")
public class StockLevelMonitor extends Observable {
    private final IInventoryRepository inventoryRepository;
    @SuppressWarnings("unused")
    private final IItemRepository itemRepository;
    
    public StockLevelMonitor(IInventoryRepository inventoryRepository, 
                           IItemRepository itemRepository) {
        this.inventoryRepository = inventoryRepository;
        this.itemRepository = itemRepository;
    }
    
    public void checkStockLevels() {
        List<BatchItem> lowStock = inventoryRepository.findBatchesNeedingReorder();
        if (!lowStock.isEmpty()) {
            setChanged();
            notifyObservers(lowStock);
        }
    }
}