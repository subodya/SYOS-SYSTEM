package com.syos.application.services;

import com.syos.domain.entities.*;
import com.syos.domain.interfaces.*;
import com.syos.domain.valueobjects.*;
import com.syos.domain.services.StockRotationService;
import com.syos.application.dto.InventoryBatchDto;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.HashMap;

public class InventoryService {
    private final IInventoryRepository inventoryRepository;
    private final IItemRepository itemRepository;
    private final StockRotationService stockRotationService;
    
    public InventoryService(IInventoryRepository inventoryRepository,
                           IItemRepository itemRepository,
                           StockRotationService stockRotationService) {
        this.inventoryRepository = inventoryRepository;
        this.itemRepository = itemRepository;
        this.stockRotationService = stockRotationService;
    }
    
    public void addInventoryBatch(InventoryBatchDto batchDto) {
        // Validate item exists
        var itemOpt = itemRepository.findByCode(batchDto.getItemCode());
        if (itemOpt.isEmpty()) {
            throw new IllegalArgumentException("Item does not exist: " + batchDto.getItemCode());
        }
        
        // Validate batch data
        validateBatchData(batchDto);
        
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
        
        // Trigger automatic reshelving if needed
        performAutomaticReshelving(batchDto.getItemCode());
    }
    
    public void performAutomaticReshelving(ItemCode itemCode) {
        // This would normally be triggered by database triggers,
        // but we can also do it programmatically
        stockRotationService.performDailyReshelving();
    }
    
    public Map<String, Quantity> getInventorySummary() {
        Map<String, Quantity> summary = new HashMap<>();
        List<Item> allItems = itemRepository.findAll();
        
        for (Item item : allItems) {
            Quantity storeQty = inventoryRepository.getTotalQuantityInStore(item.getItemCode());
            Quantity posQty = inventoryRepository.getTotalQuantityOnShelf(item.getItemCode(), BatchItem.BatchStatus.SHELF_POS);
            Quantity webQty = inventoryRepository.getTotalQuantityOnShelf(item.getItemCode(), BatchItem.BatchStatus.SHELF_WEB);
            Quantity totalQty = storeQty.add(posQty).add(webQty);
            
            summary.put(item.getItemCode().getFullCode(), totalQty);
        }
        
        return summary;
    }
    
    public List<BatchItem> getItemsNeedingReorder() {
        return inventoryRepository.findBatchesNeedingReorder();
    }
    
    public List<BatchItem> getExpiredItems() {
        return inventoryRepository.findExpiredBatches();
    }
    
    public List<BatchItem> getItemsExpiringSoon(int days) {
        return stockRotationService.getItemsExpiringSoon();
    }
    
    public void handleExpiredItems() {
        stockRotationService.handleExpiredItems();
    }
    
    public boolean isItemAvailable(ItemCode itemCode, Quantity requestedQuantity, BatchItem.BatchStatus shelfType) {
        Quantity availableQuantity = inventoryRepository.getTotalQuantityOnShelf(itemCode, shelfType);
        return availableQuantity.isGreaterThanOrEqual(requestedQuantity);
    }
    
    public Quantity getAvailableQuantity(ItemCode itemCode, BatchItem.BatchStatus shelfType) {
        return inventoryRepository.getTotalQuantityOnShelf(itemCode, shelfType);
    }
    
    public void reduceInventory(ItemCode itemCode, Quantity quantity, BatchItem.BatchStatus shelfType) {
        List<BatchItem> batches = inventoryRepository.findByItemCode(itemCode);
        Quantity remaining = quantity;
        
        // Use FIFO with expiry priority
        for (BatchItem batch : batches) {
            if (batch.getStatus() == shelfType && remaining.getValue() > 0 && batch.getQuantity().getValue() > 0) {
                if (batch.getQuantity().isGreaterThanOrEqual(remaining)) {
                    batch.reduceQuantity(remaining);
                    remaining = Quantity.zero();
                } else {
                    remaining = remaining.subtract(batch.getQuantity());
                    batch.reduceQuantity(batch.getQuantity());
                }
                inventoryRepository.updateBatch(batch);
            }
        }
        
        if (remaining.getValue() > 0) {
            throw new IllegalStateException("Insufficient inventory to fulfill request");
        }
    }
    
    private void validateBatchData(InventoryBatchDto batchDto) {
        if (batchDto.getQuantity().isZero()) {
            throw new IllegalArgumentException("Batch quantity must be greater than zero");
        }
        
        if (batchDto.getPurchaseDate().isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("Purchase date cannot be in the future");
        }
        
        if (batchDto.getExpiryDate() != null && 
            batchDto.getExpiryDate().isBefore(batchDto.getPurchaseDate())) {
            throw new IllegalArgumentException("Expiry date cannot be before purchase date");
        }
        
        if (batchDto.getCostPrice().isLessThan(Money.zero())) {
            throw new IllegalArgumentException("Cost price cannot be negative");
        }
    }
}