package com.syos.application.services;

import com.syos.domain.entities.*;
import com.syos.domain.interfaces.*;
import com.syos.domain.valueobjects.*;
import com.syos.application.dto.BillItemRequest;
import java.util.List;
import java.util.logging.Logger;
import java.util.logging.Level;

public class WebBillProcessor extends BillProcessor {
    private static final Logger LOGGER = Logger.getLogger(WebBillProcessor.class.getName());
    
    public WebBillProcessor(IItemRepository itemRepository, 
                           IInventoryRepository inventoryRepository,
                           IBillRepository billRepository) {
        super(itemRepository, inventoryRepository, billRepository);
        LOGGER.info("WebBillProcessor initialized successfully");
    }
    
    @Override
    protected void validateItems(List<BillItemRequest> itemRequests) {
        LOGGER.info("Validating " + itemRequests.size() + " items for web transaction");
        
        for (BillItemRequest request : itemRequests) {
            try {
                // Check if item exists
                var itemOpt = itemRepository.findByCode(request.getItemCode());
                if (itemOpt.isEmpty()) {
                    throw new IllegalArgumentException("Item not found: " + request.getItemCode());
                }
                
                // Check web shelf availability
                Quantity available = inventoryRepository.getTotalQuantityOnShelf(
                    request.getItemCode(), BatchItem.BatchStatus.SHELF_WEB);
                
                if (available.isLessThan(request.getQuantity())) {
                    throw new IllegalArgumentException(
                        String.format("Insufficient stock for web transaction. Item: %s, Available: %s, Requested: %s",
                                    request.getItemCode(), available, request.getQuantity()));
                }
                
                LOGGER.fine("Item validation passed: " + request.getItemCode());
                
            } catch (Exception e) {
                LOGGER.log(Level.SEVERE, "Item validation failed: " + request.getItemCode(), e);
                throw e;
            }
        }
        
        LOGGER.info("All items validated successfully for web transaction");
    }
    
    @Override
    protected void updateInventory(List<BillItemRequest> itemRequests) {
        LOGGER.info("Updating web inventory for " + itemRequests.size() + " items");
        
        for (BillItemRequest request : itemRequests) {
            try {
                List<BatchItem> batches = inventoryRepository.findByItemCode(request.getItemCode());
                Quantity remaining = request.getQuantity();
                
                // Sort batches by priority (expiring soon first, then FIFO)
                batches.sort((b1, b2) -> {
                    // Only process web shelf items
                    if (b1.getStatus() != BatchItem.BatchStatus.SHELF_WEB && 
                        b2.getStatus() != BatchItem.BatchStatus.SHELF_WEB) {
                        return 0;
                    }
                    if (b1.getStatus() != BatchItem.BatchStatus.SHELF_WEB) return 1;
                    if (b2.getStatus() != BatchItem.BatchStatus.SHELF_WEB) return -1;
                    
                    // Prioritize items expiring soon
                    boolean b1ExpiringSoon = b1.isExpiringSoon(7);
                    boolean b2ExpiringSoon = b2.isExpiringSoon(7);
                    
                    if (b1ExpiringSoon && !b2ExpiringSoon) return -1;
                    if (!b1ExpiringSoon && b2ExpiringSoon) return 1;
                    
                    // Then FIFO by purchase date
                    return b1.getPurchaseDate().compareTo(b2.getPurchaseDate());
                });
                
                for (BatchItem batch : batches) {
                    if (batch.getStatus() == BatchItem.BatchStatus.SHELF_WEB && 
                        remaining.getValue() > 0 && 
                        batch.getQuantity().getValue() > 0) {
                        
                        if (batch.getQuantity().isGreaterThanOrEqual(remaining)) {
                            // Batch has enough quantity
                            batch.reduceQuantity(remaining);
                            LOGGER.fine(String.format("Reduced batch %d by %s, remaining in batch: %s", 
                                                     batch.getBatchId(), remaining, batch.getQuantity()));
                            remaining = Quantity.zero();
                        } else {
                            // Use entire batch
                            remaining = remaining.subtract(batch.getQuantity());
                            LOGGER.fine(String.format("Exhausted batch %d, remaining needed: %s", 
                                                     batch.getBatchId(), remaining));
                            batch.reduceQuantity(batch.getQuantity());
                        }
                        
                        inventoryRepository.updateBatch(batch);
                        
                        if (remaining.isZero()) {
                            break;
                        }
                    }
                }
                
                if (remaining.getValue() > 0) {
                    throw new IllegalStateException(
                        String.format("Could not fulfill complete request for %s. Remaining: %s", 
                                    request.getItemCode(), remaining));
                }
                
                LOGGER.fine("Successfully updated inventory for: " + request.getItemCode());
                
            } catch (Exception e) {
                LOGGER.log(Level.SEVERE, "Failed to update inventory for: " + request.getItemCode(), e);
                throw new RuntimeException("Inventory update failed for: " + request.getItemCode(), e);
            }
        }
        
        LOGGER.info("Web inventory update completed successfully");
    }
    
    @Override
    protected Bill.TransactionType getTransactionType() {
        return Bill.TransactionType.WEB;
    }
    
    /**
     * Web-specific validation for customer requirements
     */
    public void validateWebCustomer(Integer customerId) {
        if (customerId == null) {
            throw new IllegalArgumentException("Customer ID is required for web transactions");
        }
        
        if (customerId <= 0) {
            throw new IllegalArgumentException("Invalid customer ID: " + customerId);
        }
        
        LOGGER.fine("Web customer validation passed: " + customerId);
    }
    
    /**
     * Check if web shelf has sufficient capacity for new stock
     */
    public boolean hasWebShelfCapacity(ItemCode itemCode, Quantity additionalQuantity) {
        try {
            Quantity currentWebStock = inventoryRepository.getTotalQuantityOnShelf(
                itemCode, BatchItem.BatchStatus.SHELF_WEB);
            
            // Assuming max web shelf capacity of 150 per item
            int maxCapacity = 150;
            return currentWebStock.add(additionalQuantity).getValue() <= maxCapacity;
            
        } catch (Exception e) {
            LOGGER.log(Level.WARNING, "Could not check web shelf capacity for: " + itemCode, e);
            return false;
        }
    }
}