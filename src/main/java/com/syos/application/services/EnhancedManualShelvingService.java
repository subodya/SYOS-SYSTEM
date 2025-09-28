// ============================================================================
// ENHANCED MANUAL SHELVING SERVICE WITH BUSINESS LOGIC
// ============================================================================

package com.syos.application.services;

import com.syos.domain.entities.*;
import com.syos.domain.interfaces.*;
import com.syos.domain.valueobjects.*;
import com.syos.domain.exceptions.*;
import java.util.*;
import java.util.stream.Collectors;

public class EnhancedManualShelvingService {
    private final IInventoryRepository inventoryRepository;
    private final IItemRepository itemRepository;
    
    // Configuration constants
    private static final int POS_SHELF_CAPACITY = 100;
    private static final int WEB_SHELF_CAPACITY = 100;
    private static final int EXPIRY_WARNING_DAYS = 7;
    
    public EnhancedManualShelvingService(IInventoryRepository inventoryRepository, 
                                       IItemRepository itemRepository) {
        this.inventoryRepository = inventoryRepository;
        this.itemRepository = itemRepository;
    }
    
    /**
     * Automatically reshelve items with FIFO and expiry priority logic
     * Call this after adding new inventory
     */
    public void performAutomaticReshelving(ItemCode itemCode) {
        System.out.println("🔄 Starting automatic reshelving for " + itemCode + "...");
        
        try {
            // 1. Validate item exists
            if (itemRepository.findByCode(itemCode).isEmpty()) {
                throw new ItemNotFoundException(itemCode.getFullCode());
            }
            
            // 2. Get current shelf levels
            StockStatus currentStatus = getStockStatus(itemCode);
            
            // 3. Calculate needed quantities
            int posNeeded = Math.max(0, POS_SHELF_CAPACITY - currentStatus.getPosQuantity().getValue());
            int webNeeded = Math.max(0, WEB_SHELF_CAPACITY - currentStatus.getWebQuantity().getValue());
            
            if (posNeeded == 0 && webNeeded == 0) {
                System.out.println("✅ Shelves are already at capacity for " + itemCode);
                return;
            }
            
            // 4. Get available store stock with smart prioritization
            List<BatchItem> availableBatches = getAvailableStoreBatchesPrioritized(itemCode);
            
            if (availableBatches.isEmpty()) {
                System.out.println("⚠️ No available store stock for " + itemCode);
                return;
            }
            
            // 5. Perform allocation
            int posAllocated = allocateToShelf(availableBatches, posNeeded, 
                                              BatchItem.BatchStatus.SHELF_POS);
            int webAllocated = allocateToShelf(availableBatches, webNeeded, 
                                              BatchItem.BatchStatus.SHELF_WEB);
            
            System.out.println("✅ Automatic reshelving completed:");
            System.out.println("   POS Shelf: +" + posAllocated + " units");
            System.out.println("   Web Shelf: +" + webAllocated + " units");
            
        } catch (Exception e) {
            System.err.println("❌ Automatic reshelving failed for " + itemCode + ": " + e.getMessage());
        }
    }
    
    /**
     * Get available store batches with intelligent prioritization
     * Priority: Expiry soon > FIFO > Never expired
     */
    private List<BatchItem> getAvailableStoreBatchesPrioritized(ItemCode itemCode) {
        List<BatchItem> allBatches = inventoryRepository.findByItemCode(itemCode);
        
        return allBatches.stream()
            .filter(batch -> batch.getStatus() == BatchItem.BatchStatus.STORE)
            .filter(batch -> batch.getQuantity().getValue() > 0)
            .filter(batch -> !batch.isExpired())
            .sorted(this::compareByShelvingPriority)
            .collect(Collectors.toList());
    }
    
    /**
     * Smart comparison for shelving priority
     * 1. Items expiring within 7 days (by expiry date)
     * 2. Older items first (FIFO)
     */
    private int compareByShelvingPriority(BatchItem batch1, BatchItem batch2) {
        // Priority 1: Items expiring soon
        boolean batch1ExpiringSoon = batch1.isExpiringSoon(EXPIRY_WARNING_DAYS);
        boolean batch2ExpiringSoon = batch2.isExpiringSoon(EXPIRY_WARNING_DAYS);
        
        if (batch1ExpiringSoon && !batch2ExpiringSoon) return -1;
        if (!batch1ExpiringSoon && batch2ExpiringSoon) return 1;
        
        // Priority 2: If both expiring soon, sort by expiry date
        if (batch1ExpiringSoon && batch2ExpiringSoon) {
            if (batch1.getExpiryDate() != null && batch2.getExpiryDate() != null) {
                return batch1.getExpiryDate().compareTo(batch2.getExpiryDate());
            }
        }
        
        // Priority 3: FIFO - older purchase date first
        return batch1.getPurchaseDate().compareTo(batch2.getPurchaseDate());
    }
    
    /**
     * Allocate batches to a specific shelf type
     */
    private int allocateToShelf(List<BatchItem> availableBatches, int needed, 
                               BatchItem.BatchStatus targetStatus) {
        int totalAllocated = 0;
        
        for (BatchItem batch : availableBatches) {
            if (needed <= 0) break;
            if (batch.getQuantity().getValue() <= 0) continue;
            
            int allocateQuantity = Math.min(batch.getQuantity().getValue(), needed);
            
            // Create new shelf batch
            BatchItem shelfBatch = new BatchItem(
                0, // Auto-generated ID
                batch.getItemCode(),
                batch.getPurchaseDate(),
                batch.getExpiryDate(),
                new Quantity(allocateQuantity),
                batch.getCostPrice()
            );
            shelfBatch.updateStatus(targetStatus);
            
            // Save new shelf batch
            inventoryRepository.saveBatch(shelfBatch);
            
            // Reduce source batch
            batch.reduceQuantity(new Quantity(allocateQuantity));
            inventoryRepository.updateBatch(batch);
            
            totalAllocated += allocateQuantity;
            needed -= allocateQuantity;
            
            System.out.println("   Moved " + allocateQuantity + " units from batch " + 
                             batch.getBatchId() + " to " + targetStatus);
        }
        
        // Clean up zero-quantity batches
        cleanupZeroQuantityBatches();
        
        return totalAllocated;
    }
    
    /**
     * Manual shelving with FIFO logic
     */
    public void moveToShelfPOSWithFIFO(ItemCode itemCode, Quantity quantity) {
        moveToShelfWithFIFO(itemCode, quantity, BatchItem.BatchStatus.SHELF_POS, "POS");
    }
    
    public void moveToShelfWebWithFIFO(ItemCode itemCode, Quantity quantity) {
        moveToShelfWithFIFO(itemCode, quantity, BatchItem.BatchStatus.SHELF_WEB, "Web");
    }
    
    private void moveToShelfWithFIFO(ItemCode itemCode, Quantity requestedQuantity, 
                                   BatchItem.BatchStatus targetStatus, String shelfName) {
        System.out.println("🔄 Moving " + requestedQuantity + " units of " + itemCode + 
                         " to " + shelfName + " shelf with FIFO logic...");
        
        // 1. Validate item exists
        if (itemRepository.findByCode(itemCode).isEmpty()) {
            throw new ItemNotFoundException(itemCode.getFullCode());
        }
        
        // 2. Get prioritized available stock
        List<BatchItem> availableBatches = getAvailableStoreBatchesPrioritized(itemCode);
        
        if (availableBatches.isEmpty()) {
            throw new InsufficientStockException(itemCode.getFullCode(), 
                requestedQuantity.getValue(), 0);
        }
        
        // 3. Check total availability
        int totalAvailable = availableBatches.stream()
            .mapToInt(batch -> batch.getQuantity().getValue())
            .sum();
            
        if (totalAvailable < requestedQuantity.getValue()) {
            throw new InsufficientStockException(itemCode.getFullCode(), 
                requestedQuantity.getValue(), totalAvailable);
        }
        
        // 4. Perform allocation
        int allocated = allocateToShelf(availableBatches, requestedQuantity.getValue(), targetStatus);
        
        System.out.println("✅ Successfully moved " + allocated + " units to " + shelfName + " shelf");
        System.out.println("   FIFO order maintained, expiry dates prioritized");
    }
    
    /**
     * Handle expired items automatically
     */
    public void handleExpiredItems() {
        System.out.println("🔍 Checking for expired items...");
        
        List<BatchItem> expiredBatches = inventoryRepository.findExpiredBatches();
        
        if (expiredBatches.isEmpty()) {
            System.out.println("✅ No expired items found!");
            return;
        }
        
        System.out.println("⚠️ Found " + expiredBatches.size() + " expired batches:");
        
        for (BatchItem batch : expiredBatches) {
            System.out.println("   Batch " + batch.getBatchId() + " - " + 
                             batch.getItemCode() + " (" + batch.getQuantity() + " units) - " +
                             "Expired: " + batch.getExpiryDate());
            
            // Mark as expired
            batch.updateStatus(BatchItem.BatchStatus.EXPIRED);
            inventoryRepository.updateBatch(batch);
        }
        
        System.out.println("✅ All expired items marked as EXPIRED status");
    }
    
    /**
     * Get items expiring soon (within warning days)
     */
    public List<BatchItem> getItemsExpiringSoon() {
        List<BatchItem> allBatches = inventoryRepository.findByStatus(BatchItem.BatchStatus.STORE);
        allBatches.addAll(inventoryRepository.findByStatus(BatchItem.BatchStatus.SHELF_POS));
        allBatches.addAll(inventoryRepository.findByStatus(BatchItem.BatchStatus.SHELF_WEB));
        
        return allBatches.stream()
            .filter(batch -> batch.isExpiringSoon(EXPIRY_WARNING_DAYS))
            .filter(batch -> !batch.isExpired())
            .sorted((b1, b2) -> {
                if (b1.getExpiryDate() == null) return 1;
                if (b2.getExpiryDate() == null) return -1;
                return b1.getExpiryDate().compareTo(b2.getExpiryDate());
            })
            .collect(Collectors.toList());
    }
    
    /**
     * Perform complete daily maintenance
     */
    public void performDailyMaintenance() {
        System.out.println("🔧 Starting daily maintenance...");
        
        // 1. Handle expired items
        handleExpiredItems();
        
        // 2. Automatic reshelving for all items with store inventory
        List<ItemCode> itemsNeedingReshelving = getItemsWithStoreInventory();
        
        System.out.println("📦 Found " + itemsNeedingReshelving.size() + 
                         " items with store inventory for reshelving");
        
        for (ItemCode itemCode : itemsNeedingReshelving) {
            performAutomaticReshelving(itemCode);
        }
        
        // 3. Generate reorder alerts
        generateReorderAlerts();
        
        System.out.println("✅ Daily maintenance completed!");
    }
    
    private List<ItemCode> getItemsWithStoreInventory() {
        List<BatchItem> storeBatches = inventoryRepository.findByStatus(BatchItem.BatchStatus.STORE);
        
        return storeBatches.stream()
            .filter(batch -> batch.getQuantity().getValue() > 0)
            .filter(batch -> !batch.isExpired())
            .map(BatchItem::getItemCode)
            .distinct()
            .collect(Collectors.toList());
    }
    
    private void generateReorderAlerts() {
        System.out.println("📊 Checking reorder levels...");
        
        List<BatchItem> lowStockItems = inventoryRepository.findBatchesNeedingReorder();
        
        if (lowStockItems.isEmpty()) {
            System.out.println("✅ All items are adequately stocked");
            return;
        }
        
        System.out.println("🚨 REORDER ALERTS:");
        
        Set<ItemCode> processedItems = new HashSet<>();
        
        for (BatchItem batch : lowStockItems) {
            if (processedItems.contains(batch.getItemCode())) continue;
            
            var itemOpt = itemRepository.findByCode(batch.getItemCode());
            if (itemOpt.isPresent()) {
                Item item = itemOpt.get();
                StockStatus status = getStockStatus(item.getItemCode());
                
                System.out.println("   📦 " + item.getItemCode() + " - " + item.getItemName());
                System.out.println("      Current: " + status.getTotalQuantity() + 
                                 " | Reorder Level: " + item.getReorderLevel());
                
                processedItems.add(batch.getItemCode());
            }
        }
    }
    
    private void cleanupZeroQuantityBatches() {
        // This would ideally be implemented in the repository
        // For now, we trust that the repository handles this
    }
    
    /**
     * Enhanced stock status with additional information
     */
public EnhancedStockStatus getDetailedStockStatus(ItemCode itemCode) {
        StockStatus basicStatus = getStockStatus(itemCode);
        
        // Get expiry information
        List<BatchItem> allBatches = inventoryRepository.findByItemCode(itemCode);
        List<BatchItem> expiringSoon = allBatches.stream()
            .filter(batch -> batch.isExpiringSoon(EXPIRY_WARNING_DAYS))
            .collect(Collectors.toList());
            
        List<BatchItem> expired = allBatches.stream()
            .filter(BatchItem::isExpired)
            .collect(Collectors.toList());
        
        return new EnhancedStockStatus(basicStatus, expiringSoon, expired);
    }
    
    public StockStatus getStockStatus(ItemCode itemCode) {
        Quantity storeQty = inventoryRepository.getTotalQuantityInStore(itemCode);
        Quantity posQty = inventoryRepository.getTotalQuantityOnShelf(
            itemCode, BatchItem.BatchStatus.SHELF_POS);
        Quantity webQty = inventoryRepository.getTotalQuantityOnShelf(
            itemCode, BatchItem.BatchStatus.SHELF_WEB);
        
        return new StockStatus(itemCode, storeQty, posQty, webQty);
    }
    
    // Helper classes
    public static class StockStatus {
        private final ItemCode itemCode;
        private final Quantity storeQuantity;
        private final Quantity posQuantity;
        private final Quantity webQuantity;
        private final Quantity totalQuantity;
        
        public StockStatus(ItemCode itemCode, Quantity storeQuantity, 
                          Quantity posQuantity, Quantity webQuantity) {
            this.itemCode = itemCode;
            this.storeQuantity = storeQuantity;
            this.posQuantity = posQuantity;
            this.webQuantity = webQuantity;
            this.totalQuantity = new Quantity(
                storeQuantity.getValue() + posQuantity.getValue() + webQuantity.getValue()
            );
        }
        
        // Getters
        public ItemCode getItemCode() { return itemCode; }
        public Quantity getStoreQuantity() { return storeQuantity; }
        public Quantity getPosQuantity() { return posQuantity; }
        public Quantity getWebQuantity() { return webQuantity; }
        public Quantity getTotalQuantity() { return totalQuantity; }
        
        @Override
        public String toString() {
            return String.format("Stock Status for %s:\n" +
                               "  📦 Store: %s\n" +
                               "  🏪 POS Shelf: %s\n" +
                               "  🌐 Web Shelf: %s\n" +
                               "  📊 Total: %s",
                               itemCode, storeQuantity, posQuantity, webQuantity, totalQuantity);
        }
    }
    
    public static class EnhancedStockStatus extends StockStatus {
        private final List<BatchItem> itemsExpiringSoon;
        private final List<BatchItem> expiredItems;
        
        public EnhancedStockStatus(StockStatus basicStatus, 
                                  List<BatchItem> itemsExpiringSoon,
                                  List<BatchItem> expiredItems) {
            super(basicStatus.getItemCode(), basicStatus.getStoreQuantity(),
                  basicStatus.getPosQuantity(), basicStatus.getWebQuantity());
            this.itemsExpiringSoon = itemsExpiringSoon;
            this.expiredItems = expiredItems;
        }
        
        @Override
        public String toString() {
            StringBuilder sb = new StringBuilder(super.toString());
            
            if (!itemsExpiringSoon.isEmpty()) {
                sb.append("\n  ⚠️ Expiring Soon: ").append(itemsExpiringSoon.size()).append(" batches");
                for (BatchItem batch : itemsExpiringSoon) {
                    sb.append("\n     Batch ").append(batch.getBatchId())
                      .append(" (").append(batch.getQuantity()).append(" units) - ")
                      .append("Expires: ").append(batch.getExpiryDate());
                }
            }
            
            if (!expiredItems.isEmpty()) {
                sb.append("\n  ❌ Expired: ").append(expiredItems.size()).append(" batches");
            }
            
            return sb.toString();
        }
        
        public List<BatchItem> getItemsExpiringSoon() { return itemsExpiringSoon; }
        public List<BatchItem> getExpiredItems() { return expiredItems; }
    }
}