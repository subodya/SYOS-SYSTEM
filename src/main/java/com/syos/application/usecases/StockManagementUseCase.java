package com.syos.application.usecases;

import com.syos.domain.entities.*;
import com.syos.domain.interfaces.*;
import com.syos.application.dto.InventoryBatchDto;
import java.util.List;

public class StockManagementUseCase {
    private final IInventoryRepository inventoryRepository;
    private final IItemRepository itemRepository;
    
    public StockManagementUseCase(IInventoryRepository inventoryRepository, 
                                 IItemRepository itemRepository) {
        this.inventoryRepository = inventoryRepository;
        this.itemRepository = itemRepository;
    }
    
    public void addInventoryBatch(InventoryBatchDto batchDto) {
        // Validate item exists
        if (itemRepository.findByCode(batchDto.getItemCode()).isEmpty()) {
            throw new IllegalArgumentException("Item does not exist: " + batchDto.getItemCode());
        }
        
        // Create and save batch
        BatchItem batch = new BatchItem(
            0, // Auto-generated ID
            batchDto.getItemCode(),
            batchDto.getPurchaseDate(),
            batchDto.getExpiryDate(),
            batchDto.getQuantity(),
            batchDto.getCostPrice()
        );
        
        inventoryRepository.saveBatch(batch);
    }
    
    public void handleExpiredItems() {
        List<BatchItem> expiredBatches = inventoryRepository.findExpiredBatches();
        
        for (BatchItem batch : expiredBatches) {
            batch.updateStatus(BatchItem.BatchStatus.EXPIRED);
            inventoryRepository.updateBatch(batch);
        }
    }
    
    public List<BatchItem> getItemsNeedingReorder() {
        return inventoryRepository.findBatchesNeedingReorder();
    }
}