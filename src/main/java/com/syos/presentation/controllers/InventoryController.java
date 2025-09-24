package com.syos.presentation.controllers;

import com.syos.application.usecases.StockManagementUseCase;
import com.syos.application.usecases.ItemManagementUseCase;
import com.syos.application.factories.ComponentFactory;
import com.syos.application.dto.InventoryBatchDto;
import com.syos.domain.entities.*;
import com.syos.domain.valueobjects.*;
import com.syos.domain.services.StockRotationService;
import java.time.LocalDate;
import java.util.*;
import java.util.logging.Logger;
import java.util.logging.Level;
import java.sql.SQLException;

/**
 * Controller for managing inventory operations
 * Handles stock management, batch operations, and inventory reporting
 */
public class InventoryController {
    private static final Logger LOGGER = Logger.getLogger(InventoryController.class.getName());
    
    private final StockManagementUseCase stockManagementUseCase;
    private final ItemManagementUseCase itemManagementUseCase;
    private final StockRotationService stockRotationService;
    private final ComponentFactory componentFactory;
    
    public InventoryController() throws SQLException {
        this.componentFactory = ComponentFactory.getInstance();
        this.stockManagementUseCase = componentFactory.createStockManagementUseCase();
        this.itemManagementUseCase = componentFactory.createItemManagementUseCase();
        this.stockRotationService = new StockRotationService(componentFactory.createInventoryRepository());
        
        LOGGER.info("InventoryController initialized successfully");
    }
    
    /**
     * Add new inventory batch
     */
    public InventoryResult addInventoryBatch(AddBatchRequest request) {
        try {
            LOGGER.info("Adding inventory batch for item: " + request.getItemCode());
            
            // Validate request
            validateAddBatchRequest(request);
            
            // Check if item exists
            var itemOpt = itemManagementUseCase.findItemByCode(request.getItemCode());
            if (itemOpt.isEmpty()) {
                return InventoryResult.failure("Item not found: " + request.getItemCode());
            }
            
            // Create batch DTO
            InventoryBatchDto batchDto = new InventoryBatchDto(
                request.getItemCode(),
                request.getPurchaseDate(),
                request.getExpiryDate(),
                request.getQuantity(),
                request.getCostPrice()
            );
            
            // Add the batch
            stockManagementUseCase.addInventoryBatch(batchDto);
            
            LOGGER.info("Inventory batch added successfully for: " + request.getItemCode());
            return InventoryResult.success("Inventory batch added successfully");
            
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Failed to add inventory batch", e);
            return InventoryResult.failure("Failed to add inventory: " + e.getMessage());
        }
    }
    
    /**
     * Get comprehensive inventory summary
     */
    public InventorySummaryResult getInventorySummary() {
        try {
            LOGGER.info("Generating inventory summary");
            
            List<Item> allItems = itemManagementUseCase.getAllItems();
            List<InventoryItemSummary> summaries = new ArrayList<>();
            
            for (Item item : allItems) {
                Quantity storeQty = componentFactory.createInventoryRepository()
                    .getTotalQuantityInStore(item.getItemCode());
                Quantity posQty = componentFactory.createInventoryRepository()
                    .getTotalQuantityOnShelf(item.getItemCode(), BatchItem.BatchStatus.SHELF_POS);
                Quantity webQty = componentFactory.createInventoryRepository()
                    .getTotalQuantityOnShelf(item.getItemCode(), BatchItem.BatchStatus.SHELF_WEB);
                
                boolean needsReorder = storeQty.add(posQty).add(webQty).isLessThan(item.getReorderLevel());
                
                summaries.add(new InventoryItemSummary(
                    item, storeQty, posQty, webQty, needsReorder));
            }
            
            return InventorySummaryResult.success(summaries);
            
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Failed to generate inventory summary", e);
            return InventorySummaryResult.failure("Failed to generate inventory summary: " + e.getMessage());
        }
    }
    
    /**
     * Get items that are expired
     */
    public ExpiredItemsResult getExpiredItems() {
        try {
            LOGGER.info("Retrieving expired items");
            
            List<BatchItem> expiredBatches = componentFactory.createInventoryRepository()
                .findExpiredBatches();
            
            return ExpiredItemsResult.success(expiredBatches);
            
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Failed to retrieve expired items", e);
            return ExpiredItemsResult.failure("Failed to retrieve expired items: " + e.getMessage());
        }
    }
    
    /**
     * Get items expiring soon
     */
    public ExpiringSoonResult getItemsExpiringSoon(int days) {
        try {
            LOGGER.info("Retrieving items expiring within " + days + " days");
            
            List<BatchItem> allBatches = componentFactory.createInventoryRepository()
                .findByStatus(BatchItem.BatchStatus.STORE);
            
            List<BatchItem> expiringSoon = allBatches.stream()
                .filter(batch -> batch.isExpiringSoon(days) && !batch.isExpired())
                .toList();
            
            return ExpiringSoonResult.success(expiringSoon, days);
            
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Failed to retrieve items expiring soon", e);
            return ExpiringSoonResult.failure("Failed to retrieve items expiring soon: " + e.getMessage());
        }
    }
    
    /**
     * Get items needing reorder
     */
    public ReorderItemsResult getItemsNeedingReorder() {
        try {
            LOGGER.info("Retrieving items needing reorder");
            
            List<BatchItem> lowStockBatches = stockManagementUseCase.getItemsNeedingReorder();
            Map<ItemCode, ReorderInfo> reorderMap = new HashMap<>();
            
            for (BatchItem batch : lowStockBatches) {
                if (!reorderMap.containsKey(batch.getItemCode())) {
                    var itemOpt = itemManagementUseCase.findItemByCode(batch.getItemCode());
                    if (itemOpt.isPresent()) {
                        Item item = itemOpt.get();
                        Quantity totalStock = componentFactory.createInventoryRepository()
                            .getTotalQuantityInStore(item.getItemCode())
                            .add(componentFactory.createInventoryRepository()
                                .getTotalQuantityOnShelf(item.getItemCode(), BatchItem.BatchStatus.SHELF_POS))
                            .add(componentFactory.createInventoryRepository()
                                .getTotalQuantityOnShelf(item.getItemCode(), BatchItem.BatchStatus.SHELF_WEB));
                        
                        if (totalStock.isLessThan(item.getReorderLevel())) {
                            reorderMap.put(batch.getItemCode(), 
                                new ReorderInfo(item, totalStock, calculatePriority(totalStock, item.getReorderLevel())));
                        }
                    }
                }
            }
            
            return ReorderItemsResult.success(new ArrayList<>(reorderMap.values()));
            
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Failed to retrieve items needing reorder", e);
            return ReorderItemsResult.failure("Failed to retrieve reorder items: " + e.getMessage());
        }
    }
    
    /**
     * Perform manual stock rotation
     */
    public RotationResult performStockRotation() {
        try {
            LOGGER.info("Performing manual stock rotation");
            
            stockRotationService.performDailyReshelving();
            stockRotationService.handleExpiredItems();
            
            return RotationResult.success("Stock rotation completed successfully");
            
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Stock rotation failed", e);
            return RotationResult.failure("Stock rotation failed: " + e.getMessage());
        }
    }
    
    /**
     * Get batch details for specific item
     */
    public BatchDetailsResult getBatchDetails(ItemCode itemCode) {
        try {
            LOGGER.info("Retrieving batch details for: " + itemCode);
            
            List<BatchItem> batches = componentFactory.createInventoryRepository()
                .findByItemCode(itemCode);
            
            return BatchDetailsResult.success(batches);
            
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Failed to retrieve batch details", e);
            return BatchDetailsResult.failure("Failed to retrieve batch details: " + e.getMessage());
        }
    }
    
    private void validateAddBatchRequest(AddBatchRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Add batch request cannot be null");
        }
        
        if (request.getItemCode() == null) {
            throw new IllegalArgumentException("Item code is required");
        }
        
        if (request.getQuantity() == null || request.getQuantity().isZero()) {
            throw new IllegalArgumentException("Quantity must be greater than zero");
        }
        
        if (request.getCostPrice() == null || request.getCostPrice().isLessThan(Money.zero())) {
            throw new IllegalArgumentException("Cost price must be non-negative");
        }
        
        if (request.getPurchaseDate() == null) {
            throw new IllegalArgumentException("Purchase date is required");
        }
        
        if (request.getPurchaseDate().isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("Purchase date cannot be in the future");
        }
        
        if (request.getExpiryDate() != null && 
            request.getExpiryDate().isBefore(request.getPurchaseDate())) {
            throw new IllegalArgumentException("Expiry date cannot be before purchase date");
        }
    }
    
    private String calculatePriority(Quantity currentStock, Quantity reorderLevel) {
        if (currentStock.isZero()) return "CRITICAL";
        
        double ratio = (double) currentStock.getValue() / reorderLevel.getValue();
        if (ratio <= 0.2) return "CRITICAL";
        if (ratio <= 0.5) return "HIGH";
        if (ratio <= 0.8) return "MEDIUM";
        return "LOW";
    }
    
    // ============================================================================
    // REQUEST AND RESULT CLASSES
    // ============================================================================
    
    public static class AddBatchRequest {
        private final ItemCode itemCode;
        private final LocalDate purchaseDate;
        private final LocalDate expiryDate;
        private final Quantity quantity;
        private final Money costPrice;
        
        public AddBatchRequest(ItemCode itemCode, LocalDate purchaseDate, LocalDate expiryDate,
                              Quantity quantity, Money costPrice) {
            this.itemCode = itemCode;
            this.purchaseDate = purchaseDate;
            this.expiryDate = expiryDate;
            this.quantity = quantity;
            this.costPrice = costPrice;
        }
        
        // Getters
        public ItemCode getItemCode() { return itemCode; }
        public LocalDate getPurchaseDate() { return purchaseDate; }
        public LocalDate getExpiryDate() { return expiryDate; }
        public Quantity getQuantity() { return quantity; }
        public Money getCostPrice() { return costPrice; }
    }
    
    public static class InventoryResult {
        private final boolean success;
        private final String message;
        
        private InventoryResult(boolean success, String message) {
            this.success = success;
            this.message = message;
        }
        
        public static InventoryResult success(String message) {
            return new InventoryResult(true, message);
        }
        
        public static InventoryResult failure(String message) {
            return new InventoryResult(false, message);
        }
        
        public boolean isSuccess() { return success; }
        public String getMessage() { return message; }
    }
    
    public static class InventorySummaryResult {
        private final boolean success;
        private final String message;
        private final List<InventoryItemSummary> summaries;
        
        private InventorySummaryResult(boolean success, String message, List<InventoryItemSummary> summaries) {
            this.success = success;
            this.message = message;
            this.summaries = summaries != null ? new ArrayList<>(summaries) : new ArrayList<>();
        }
        
        public static InventorySummaryResult success(List<InventoryItemSummary> summaries) {
            return new InventorySummaryResult(true, "Inventory summary generated successfully", summaries);
        }
        
        public static InventorySummaryResult failure(String message) {
            return new InventorySummaryResult(false, message, null);
        }
        
        public boolean isSuccess() { return success; }
        public String getMessage() { return message; }
        public List<InventoryItemSummary> getSummaries() { return new ArrayList<>(summaries); }
    }
    
    public static class InventoryItemSummary {
        private final Item item;
        private final Quantity storeQuantity;
        private final Quantity posQuantity;
        private final Quantity webQuantity;
        private final Quantity totalQuantity;
        private final boolean needsReorder;
        
        public InventoryItemSummary(Item item, Quantity storeQty, Quantity posQty, Quantity webQty, boolean needsReorder) {
            this.item = item;
            this.storeQuantity = storeQty;
            this.posQuantity = posQty;
            this.webQuantity = webQty;
            this.totalQuantity = storeQty.add(posQty).add(webQty);
            this.needsReorder = needsReorder;
        }
        
        // Getters
        public Item getItem() { return item; }
        public Quantity getStoreQuantity() { return storeQuantity; }
        public Quantity getPosQuantity() { return posQuantity; }
        public Quantity getWebQuantity() { return webQuantity; }
        public Quantity getTotalQuantity() { return totalQuantity; }
        public boolean needsReorder() { return needsReorder; }
    }
    
    public static class ExpiredItemsResult {
        private final boolean success;
        private final String message;
        private final List<BatchItem> expiredBatches;
        
        private ExpiredItemsResult(boolean success, String message, List<BatchItem> expiredBatches) {
            this.success = success;
            this.message = message;
            this.expiredBatches = expiredBatches != null ? new ArrayList<>(expiredBatches) : new ArrayList<>();
        }
        
        public static ExpiredItemsResult success(List<BatchItem> expiredBatches) {
            return new ExpiredItemsResult(true, "Expired items retrieved successfully", expiredBatches);
        }
        
        public static ExpiredItemsResult failure(String message) {
            return new ExpiredItemsResult(false, message, null);
        }
        
        public boolean isSuccess() { return success; }
        public String getMessage() { return message; }
        public List<BatchItem> getExpiredBatches() { return new ArrayList<>(expiredBatches); }
    }
    
    public static class ExpiringSoonResult {
        private final boolean success;
        private final String message;
        private final List<BatchItem> expiringSoonBatches;
        private final int warningDays;
        
        private ExpiringSoonResult(boolean success, String message, List<BatchItem> expiringSoonBatches, int warningDays) {
            this.success = success;
            this.message = message;
            this.expiringSoonBatches = expiringSoonBatches != null ? new ArrayList<>(expiringSoonBatches) : new ArrayList<>();
            this.warningDays = warningDays;
        }
        
        public static ExpiringSoonResult success(List<BatchItem> expiringSoonBatches, int warningDays) {
            return new ExpiringSoonResult(true, "Items expiring soon retrieved successfully", expiringSoonBatches, warningDays);
        }
        
        public static ExpiringSoonResult failure(String message) {
            return new ExpiringSoonResult(false, message, null, 0);
        }
        
        public boolean isSuccess() { return success; }
        public String getMessage() { return message; }
        public List<BatchItem> getExpiringSoonBatches() { return new ArrayList<>(expiringSoonBatches); }
        public int getWarningDays() { return warningDays; }
    }
    
    public static class ReorderItemsResult {
        private final boolean success;
        private final String message;
        private final List<ReorderInfo> reorderItems;
        
        private ReorderItemsResult(boolean success, String message, List<ReorderInfo> reorderItems) {
            this.success = success;
            this.message = message;
            this.reorderItems = reorderItems != null ? new ArrayList<>(reorderItems) : new ArrayList<>();
        }
        
        public static ReorderItemsResult success(List<ReorderInfo> reorderItems) {
            return new ReorderItemsResult(true, "Reorder items retrieved successfully", reorderItems);
        }
        
        public static ReorderItemsResult failure(String message) {
            return new ReorderItemsResult(false, message, null);
        }
        
        public boolean isSuccess() { return success; }
        public String getMessage() { return message; }
        public List<ReorderInfo> getReorderItems() { return new ArrayList<>(reorderItems); }
    }
    
    public static class ReorderInfo {
        private final Item item;
        private final Quantity currentStock;
        private final String priority;
        
        public ReorderInfo(Item item, Quantity currentStock, String priority) {
            this.item = item;
            this.currentStock = currentStock;
            this.priority = priority;
        }
        
        public Item getItem() { return item; }
        public Quantity getCurrentStock() { return currentStock; }
        public String getPriority() { return priority; }
    }
    
    public static class RotationResult {
        private final boolean success;
        private final String message;
        
        private RotationResult(boolean success, String message) {
            this.success = success;
            this.message = message;
        }
        
        public static RotationResult success(String message) {
            return new RotationResult(true, message);
        }
        
        public static RotationResult failure(String message) {
            return new RotationResult(false, message);
        }
        
        public boolean isSuccess() { return success; }
        public String getMessage() { return message; }
    }
    
    public static class BatchDetailsResult {
        private final boolean success;
        private final String message;
        private final List<BatchItem> batches;
        
        private BatchDetailsResult(boolean success, String message, List<BatchItem> batches) {
            this.success = success;
            this.message = message;
            this.batches = batches != null ? new ArrayList<>(batches) : new ArrayList<>();
        }
        
        public static BatchDetailsResult success(List<BatchItem> batches) {
            return new BatchDetailsResult(true, "Batch details retrieved successfully", batches);
        }
        
        public static BatchDetailsResult failure(String message) {
            return new BatchDetailsResult(false, message, null);
        }
        
        public boolean isSuccess() { return success; }
        public String getMessage() { return message; }
        public List<BatchItem> getBatches() { return new ArrayList<>(batches); }
    }
}