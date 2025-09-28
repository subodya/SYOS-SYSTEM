// ============================================================================
// MANUAL SHELVING SERVICE
// ============================================================================

package com.syos.application.services;

import com.syos.domain.entities.*;
import com.syos.domain.interfaces.*;
import com.syos.domain.valueobjects.*;
import com.syos.domain.exceptions.*;
import java.sql.*;
import java.util.List;
import java.util.ArrayList;

public class ManualShelvingService {
    private final IInventoryRepository inventoryRepository;
    private final IItemRepository itemRepository;
    
    public ManualShelvingService(IInventoryRepository inventoryRepository, 
                               IItemRepository itemRepository) {
        this.inventoryRepository = inventoryRepository;
        this.itemRepository = itemRepository;
    }
    
    /**
     * Manually move stock from STORE to POS shelf
     */
    public void moveToShelfPOS(ItemCode itemCode, Quantity quantity) {
        moveToShelf(itemCode, quantity, BatchItem.BatchStatus.SHELF_POS, "POS");
    }
    
    /**
     * Manually move stock from STORE to Web shelf
     */
    public void moveToShelfWeb(ItemCode itemCode, Quantity quantity) {
        moveToShelf(itemCode, quantity, BatchItem.BatchStatus.SHELF_WEB, "Web");
    }
    
    private void moveToShelf(ItemCode itemCode, Quantity requestedQuantity, 
                           BatchItem.BatchStatus targetStatus, String shelfName) {
        
        // 1. Validate item exists
        if (itemRepository.findByCode(itemCode).isEmpty()) {
            throw new ItemNotFoundException(itemCode.getFullCode());
        }
        
        // 2. Get available store stock
        List<BatchItem> storeStock = getAvailableStoreStock(itemCode);
        if (storeStock.isEmpty()) {
            throw new InsufficientStockException(itemCode.getFullCode(), 
                requestedQuantity.getValue(), 0);
        }
        
        // 3. Check if we have enough total stock
        Quantity totalAvailable = calculateTotalAvailable(storeStock);
        if (totalAvailable.isLessThan(requestedQuantity)) {
            throw new InsufficientStockException(itemCode.getFullCode(), 
                requestedQuantity.getValue(), totalAvailable.getValue());
        }
        
        // 4. Perform the stock movement
        Quantity remaining = requestedQuantity;
        List<StockMovement> movements = new ArrayList<>();
        
        for (BatchItem batch : storeStock) {
            if (remaining.isZero()) break;
            
            if (batch.getQuantity().isGreaterThanOrEqual(remaining)) {
                // This batch can fulfill remaining quantity
                movements.add(new StockMovement(batch, remaining));
                remaining = Quantity.zero();
            } else {
                // Use entire batch and continue
                movements.add(new StockMovement(batch, batch.getQuantity()));
                remaining = remaining.subtract(batch.getQuantity());
            }
        }
        
        // 5. Execute the movements
        executeStockMovements(movements, targetStatus);
        
        System.out.println("✅ Successfully moved " + requestedQuantity + 
                         " units of " + itemCode + " to " + shelfName + " shelf");
    }
    
    private List<BatchItem> getAvailableStoreStock(ItemCode itemCode) {
        List<BatchItem> allBatches = inventoryRepository.findByItemCode(itemCode);
        List<BatchItem> storeStock = new ArrayList<>();
        
        for (BatchItem batch : allBatches) {
            if (batch.getStatus() == BatchItem.BatchStatus.STORE && 
                batch.getQuantity().getValue() > 0 && 
                !batch.isExpired()) {
                storeStock.add(batch);
            }
        }
        
        // Sort by smart prioritization (same as automatic reshelving)
        storeStock.sort((b1, b2) -> {
            // Priority 1: Items expiring within 7 days
            boolean b1ExpiringSoon = b1.isExpiringSoon(7);
            boolean b2ExpiringSoon = b2.isExpiringSoon(7);
            
            if (b1ExpiringSoon && !b2ExpiringSoon) return -1;
            if (!b1ExpiringSoon && b2ExpiringSoon) return 1;
            
            // Priority 2: FIFO within same priority
            return b1.getPurchaseDate().compareTo(b2.getPurchaseDate());
        });
        
        return storeStock;
    }
    
    private Quantity calculateTotalAvailable(List<BatchItem> batches) {
        int total = 0;
        for (BatchItem batch : batches) {
            total += batch.getQuantity().getValue();
        }
        return new Quantity(total);
    }
    
    private void executeStockMovements(List<StockMovement> movements, 
                                     BatchItem.BatchStatus targetStatus) {
        for (StockMovement movement : movements) {
            BatchItem sourceBatch = movement.getSourceBatch();
            Quantity moveQuantity = movement.getMoveQuantity();
            
            // Create new shelf batch
            BatchItem shelfBatch = new BatchItem(
                0, // Will be auto-generated
                sourceBatch.getItemCode(),
                sourceBatch.getPurchaseDate(),
                sourceBatch.getExpiryDate(),
                moveQuantity,
                sourceBatch.getCostPrice()
            );
            shelfBatch.updateStatus(targetStatus);
            
            // Save new shelf batch
            inventoryRepository.saveBatch(shelfBatch);
            
            // Reduce source batch quantity
            sourceBatch.reduceQuantity(moveQuantity);
            inventoryRepository.updateBatch(sourceBatch);
        }
    }
    
    /**
     * Get current stock levels for an item across all locations
     */
    public StockStatus getStockStatus(ItemCode itemCode) {
        Quantity storeQty = inventoryRepository.getTotalQuantityInStore(itemCode);
        Quantity posQty = inventoryRepository.getTotalQuantityOnShelf(
            itemCode, BatchItem.BatchStatus.SHELF_POS);
        Quantity webQty = inventoryRepository.getTotalQuantityOnShelf(
            itemCode, BatchItem.BatchStatus.SHELF_WEB);
        
        return new StockStatus(itemCode, storeQty, posQty, webQty);
    }
    
    /**
     * Force trigger the automatic reshelving procedure manually
     */
    public void triggerAutoReshelving(ItemCode itemCode) {
        try {
            // Call the stored procedure directly
            String sql = "CALL sp_reshelve_item(?)";
            Connection conn = getConnection(); // You'll need to get this from your repository
            
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setString(1, itemCode.getFullCode());
                stmt.execute();
                System.out.println("✅ Auto-reshelving triggered for " + itemCode);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Error triggering auto-reshelving: " + e.getMessage(), e);
        }
    }
    
    private Connection getConnection() throws SQLException {
        // You'll need to get this from your DatabaseConnection singleton
        // This is a simplified version - integrate with your existing connection management
        return com.syos.infrastructure.persistence.DatabaseConnection.getInstance().getConnection();
    }
    
    // Helper classes
    private static class StockMovement {
        private final BatchItem sourceBatch;
        private final Quantity moveQuantity;
        
        public StockMovement(BatchItem sourceBatch, Quantity moveQuantity) {
            this.sourceBatch = sourceBatch;
            this.moveQuantity = moveQuantity;
        }
        
        public BatchItem getSourceBatch() { return sourceBatch; }
        public Quantity getMoveQuantity() { return moveQuantity; }
    }
    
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
                               "  Store: %s\n" +
                               "  POS Shelf: %s\n" +
                               "  Web Shelf: %s\n" +
                               "  Total: %s",
                               itemCode, storeQuantity, posQuantity, webQuantity, totalQuantity);
        }
    }
}