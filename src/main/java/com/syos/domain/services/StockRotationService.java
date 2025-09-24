package com.syos.domain.services;

import com.syos.domain.entities.BatchItem;
import com.syos.domain.interfaces.IInventoryRepository;
import com.syos.domain.valueobjects.ItemCode;
import com.syos.domain.valueobjects.Quantity;
import java.util.List;
import java.util.Comparator;
import java.util.stream.Collectors;

public class StockRotationService {
    private final IInventoryRepository inventoryRepository;
    private static final int EXPIRY_WARNING_DAYS = 7;
    private static final int DEFAULT_SHELF_CAPACITY = 100;
    
    public StockRotationService(IInventoryRepository inventoryRepository) {
        this.inventoryRepository = inventoryRepository;
    }
    
    public void performDailyReshelving() {
        List<BatchItem> storeBatches = inventoryRepository.findByStatus(BatchItem.BatchStatus.STORE);
        
        // Group by item code and process each item type
        storeBatches.stream()
            .collect(Collectors.groupingBy(BatchItem::getItemCode))
            .forEach(this::reshelveBatchesForItem);
    }
    
    private void reshelveBatchesForItem(ItemCode itemCode, List<BatchItem> batches) {
        // Filter out expired items
        List<BatchItem> validBatches = batches.stream()
            .filter(batch -> !batch.isExpired())
            .sorted(createShelvingComparator())
            .collect(Collectors.toList());
        
        int posShelfCapacity = calculateRemainingShelfCapacity(itemCode, BatchItem.BatchStatus.SHELF_POS);
        int webShelfCapacity = calculateRemainingShelfCapacity(itemCode, BatchItem.BatchStatus.SHELF_WEB);
        
        for (BatchItem batch : validBatches) {
            if (posShelfCapacity > 0) {
                int allocateToPOS = Math.min(batch.getQuantity().getValue(), posShelfCapacity);
                if (allocateToPOS > 0) {
                    allocateToShelf(batch, allocateToPOS, BatchItem.BatchStatus.SHELF_POS);
                    posShelfCapacity -= allocateToPOS;
                }
            }
            
            if (batch.getQuantity().getValue() > 0 && webShelfCapacity > 0) {
                int allocateToWeb = Math.min(batch.getQuantity().getValue(), webShelfCapacity);
                if (allocateToWeb > 0) {
                    allocateToShelf(batch, allocateToWeb, BatchItem.BatchStatus.SHELF_WEB);
                    webShelfCapacity -= allocateToWeb;
                }
            }
            
            if (posShelfCapacity == 0 && webShelfCapacity == 0) {
                break; // Both shelves are full
            }
        }
    }
    
    private int calculateRemainingShelfCapacity(ItemCode itemCode, BatchItem.BatchStatus shelfType) {
        Quantity currentStock = inventoryRepository.getTotalQuantityOnShelf(itemCode, shelfType);
        return Math.max(0, DEFAULT_SHELF_CAPACITY - currentStock.getValue());
    }
    
    private Comparator<BatchItem> createShelvingComparator() {
        return (batch1, batch2) -> {
            // First priority: Items expiring within warning period
            boolean batch1ExpiringSoon = batch1.isExpiringSoon(EXPIRY_WARNING_DAYS);
            boolean batch2ExpiringSoon = batch2.isExpiringSoon(EXPIRY_WARNING_DAYS);
            
            if (batch1ExpiringSoon && !batch2ExpiringSoon) return -1;
            if (!batch1ExpiringSoon && batch2ExpiringSoon) return 1;
            
            // If both expiring soon, prioritize by expiry date
            if (batch1ExpiringSoon && batch2ExpiringSoon) {
                if (batch1.getExpiryDate() != null && batch2.getExpiryDate() != null) {
                    return batch1.getExpiryDate().compareTo(batch2.getExpiryDate());
                }
            }
            
            // Otherwise, use FIFO (older first)
            return batch1.getPurchaseDate().compareTo(batch2.getPurchaseDate());
        };
    }
    
    private void allocateToShelf(BatchItem batch, int quantity, BatchItem.BatchStatus shelfStatus) {
        // Create new shelf batch
        BatchItem shelfBatch = new BatchItem(
            0, // Auto-generated ID
            batch.getItemCode(),
            batch.getPurchaseDate(),
            batch.getExpiryDate(),
            new Quantity(quantity),
            batch.getCostPrice()
        );
        shelfBatch.updateStatus(shelfStatus);
        
        // Reduce quantity from store batch
        batch.reduceQuantity(new Quantity(quantity));
        
        // Save changes
        inventoryRepository.saveBatch(shelfBatch);
        inventoryRepository.updateBatch(batch);
    }
    
    public void handleExpiredItems() {
        List<BatchItem> expiredBatches = inventoryRepository.findExpiredBatches();
        
        for (BatchItem batch : expiredBatches) {
            batch.updateStatus(BatchItem.BatchStatus.EXPIRED);
            inventoryRepository.updateBatch(batch);
            System.out.println("EXPIRED: " + batch.getItemCode() + 
                             " Batch ID: " + batch.getBatchId() + 
                             " Quantity: " + batch.getQuantity());
        }
    }
    
    public List<BatchItem> getItemsExpiringSoon() {
        return inventoryRepository.findByStatus(BatchItem.BatchStatus.STORE)
            .stream()
            .filter(batch -> batch.isExpiringSoon(EXPIRY_WARNING_DAYS))
            .sorted(Comparator.comparing(BatchItem::getExpiryDate))
            .collect(Collectors.toList());
    }
}